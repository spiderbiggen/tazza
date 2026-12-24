//! Requests to addresses that users enter. The server may stand in a home network, so they must
//! only lead to the public internet.

use async_trait::async_trait;
use reqwest::dns::{Addrs, Name, Resolve, Resolving};
use reqwest::redirect::Policy;
use reqwest::{Client, Url};
use std::net::{IpAddr, Ipv4Addr, Ipv6Addr, SocketAddr};
use std::sync::Arc;
use std::time::Duration;

const TIMEOUT: Duration = Duration::from_secs(20);
const MAX_REDIRECTS: usize = 5;

/// Says what makes the request, and does not pretend to be a browser.
const USER_AGENT: &str = "coffee-catalog-importer/1.0";

#[derive(thiserror::Error, Debug, Clone, Copy, PartialEq, Eq)]
pub enum FetchError {
    /// Also for an address that is not public, so that nobody can look around in the network.
    #[error("the shop cannot be reached")]
    Unreachable,
    #[error("the shop does not allow this")]
    Refused,
    #[error("there is nothing at this address")]
    NotFound,
    #[error("the response is too large")]
    TooLarge,
}

/// Reads files from the internet.
#[async_trait]
pub trait Web: Send + Sync {
    /// The file at the `url`, of at most `limit` bytes.
    async fn get(&self, url: Url, limit: usize) -> Result<Vec<u8>, FetchError>;
}

/// The public internet, over HTTPS.
pub struct PublicWeb(Client);

impl PublicWeb {
    pub fn new() -> reqwest::Result<Self> {
        let redirects = Policy::custom(|attempt| {
            if attempt.previous().len() > MAX_REDIRECTS || !is_allowed(attempt.url()) {
                attempt.stop()
            } else {
                attempt.follow()
            }
        });
        let client = Client::builder()
            .https_only(true)
            // A proxy would resolve the names itself.
            .no_proxy()
            .dns_resolver(Arc::new(PublicAddresses))
            .redirect(redirects)
            .timeout(TIMEOUT)
            .user_agent(USER_AGENT)
            .build()?;
        Ok(Self(client))
    }
}

#[async_trait]
impl Web for PublicWeb {
    async fn get(&self, url: Url, limit: usize) -> Result<Vec<u8>, FetchError> {
        if !is_allowed(&url) {
            return Err(FetchError::Unreachable);
        }
        let request = self.0.get(url).send().await;
        let mut response = request.map_err(|_| FetchError::Unreachable)?;
        check(response.status().as_u16())?;
        let mut file = Vec::new();
        while let Some(chunk) = response
            .chunk()
            .await
            .map_err(|_| FetchError::Unreachable)?
        {
            if file.len() + chunk.len() > limit {
                return Err(FetchError::TooLarge);
            }
            file.extend_from_slice(&chunk);
        }
        Ok(file)
    }
}

/// Why there is no file in a response with this HTTP status.
fn check(status: u16) -> Result<(), FetchError> {
    match status {
        200..=299 => Ok(()),
        404 | 410 => Err(FetchError::NotFound),
        401 | 403 | 429 => Err(FetchError::Refused),
        _ => Err(FetchError::Unreachable),
    }
}

/// True for HTTPS on its usual port, to a name. An IP address would not go past the resolver.
fn is_allowed(url: &Url) -> bool {
    url.scheme() == "https" && url.port().is_none() && url.domain().is_some()
}

/// Resolves names to their public addresses. The connection is made to what this returns, so a name
/// cannot lead somewhere else after the check.
struct PublicAddresses;

impl Resolve for PublicAddresses {
    fn resolve(&self, name: Name) -> Resolving {
        Box::pin(async move {
            let found = tokio::net::lookup_host((name.as_str(), 0)).await?;
            let public: Vec<SocketAddr> = found.filter(|address| is_public(address.ip())).collect();
            if public.is_empty() {
                return Err("no public address".into());
            }
            Ok(Box::new(public.into_iter()) as Addrs)
        })
    }
}

fn is_public(address: IpAddr) -> bool {
    match address.to_canonical() {
        IpAddr::V4(address) => is_public_v4(address),
        IpAddr::V6(address) => is_public_v6(address),
    }
}

fn is_public_v4(address: Ipv4Addr) -> bool {
    let [a, b, c, _] = address.octets();
    !(a == 0
        || a >= 224
        || address.is_loopback()
        || address.is_private()
        || address.is_link_local()
        || address.is_documentation()
        // Shared by the customers of a provider, and used by some VPNs.
        || (a == 100 && (64..128).contains(&b))
        || (a == 192 && b == 0 && c == 0)
        // For measuring networks.
        || (a == 198 && (18..20).contains(&b)))
}

fn is_public_v6(address: Ipv6Addr) -> bool {
    let [a, b, ..] = address.segments();
    // 2000::/3 holds every public address, and three ranges that can stand for an IPv4 address or
    // are for documentation.
    a & 0xe000 == 0x2000 && a != 0x2002 && !(a == 0x2001 && (b == 0 || b == 0xdb8))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn only_public_addresses_are_used() {
        for address in [
            "23.227.38.65",
            "1.1.1.1",
            "2606:4700::6810:1",
            "::ffff:1.1.1.1",
        ] {
            assert!(is_public(address.parse().unwrap()), "{address}");
        }
        for address in [
            "0.0.0.0",
            "10.0.0.1",
            "100.64.0.1",
            "127.0.0.1",
            "169.254.169.254",
            "172.17.0.2",
            "192.0.0.1",
            "192.168.1.1",
            "198.18.0.1",
            "203.0.113.1",
            "224.0.0.1",
            "255.255.255.255",
            "::",
            "::1",
            "::ffff:192.168.1.1",
            "64:ff9b::c0a8:101",
            "2001::1",
            "2001:db8::1",
            "2002:c0a8:101::1",
            "fd00::1",
            "fe80::1",
            "ff02::1",
        ] {
            assert!(!is_public(address.parse().unwrap()), "{address}");
        }
    }

    #[test]
    fn only_https_to_a_name_is_requested() {
        assert!(is_allowed(
            &Url::parse("https://kiln.example/products.json").unwrap()
        ));
        assert!(is_allowed(
            &Url::parse("https://kiln.example:443/").unwrap()
        ));
        for url in [
            "http://kiln.example/",
            "https://kiln.example:8443/",
            "https://192.168.1.1/",
            "https://[::1]/",
            "https://2130706433/",
            "file:///etc/passwd",
        ] {
            assert!(!is_allowed(&Url::parse(url).unwrap()), "{url}");
        }
    }

    #[tokio::test]
    async fn a_name_with_only_a_local_address_is_unreachable() {
        let _ = rustls::crypto::aws_lc_rs::default_provider().install_default();
        let web = PublicWeb::new().unwrap();

        for url in [
            "https://localhost/",
            "https://127.0.0.1/",
            "http://localhost/",
        ] {
            let result = web.get(Url::parse(url).unwrap(), 10).await;
            assert_eq!(result, Err(FetchError::Unreachable), "{url}");
        }
        let resolved = PublicAddresses.resolve("localhost".parse().unwrap()).await;
        assert_eq!(resolved.err().unwrap().to_string(), "no public address");
    }

    #[test]
    fn a_status_says_why_there_is_no_file() {
        assert_eq!(check(200), Ok(()));
        assert_eq!(check(404), Err(FetchError::NotFound));
        for refused in [401, 403, 429] {
            assert_eq!(check(refused), Err(FetchError::Refused));
        }
        for other in [302, 500, 503] {
            assert_eq!(check(other), Err(FetchError::Unreachable));
        }
    }
}
