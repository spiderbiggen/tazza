//! Limits how often one client may use the token endpoints, so passwords cannot be guessed.

use std::collections::HashMap;
use std::net::{IpAddr, Ipv4Addr, Ipv6Addr, SocketAddr};
use std::sync::{Mutex, PoisonError};
use std::time::{Duration, Instant};

use axum::extract::{ConnectInfo, Request, State};
use axum::http::HeaderName;
use axum::middleware::Next;
use axum::response::Response;
use ipnet::{AddrParseError, IpNet};

use crate::AppState;
use crate::error::Error;

/// Requests that a client may send at once.
const BURST: u32 = 10;

/// How long it takes until a client may send one more.
const INTERVAL: Duration = Duration::from_secs(6);

/// The number of clients above which those that may send a full burst again are forgotten.
const CLEANUP_ABOVE: usize = 1_000;

/// Counts requests per client address.
#[derive(Default)]
pub struct RateLimit {
    /// Where the proxy puts the address of the client. Only set when there is such a proxy.
    header: Option<HeaderName>,
    /// The only ones whose header counts, or empty when there is no way around the proxy.
    trusted: Vec<IpNet>,
    /// When each client has all of its burst again.
    recovered_at: Mutex<HashMap<IpAddr, Instant>>,
}

impl RateLimit {
    pub fn new(header: Option<HeaderName>, trusted: Vec<IpNet>) -> Self {
        Self {
            header,
            trusted,
            recovered_at: Mutex::default(),
        }
    }

    fn client(&self, request: &Request) -> IpAddr {
        let sender = self.sender(request);
        let from_header = self.header.as_ref().and_then(|name| {
            let value = request.headers().get(name)?.to_str().ok()?;
            value.trim().parse().ok()
        });
        let address = from_header.filter(|_| self.trusts(sender)).or(sender);
        network(address.unwrap_or(Ipv4Addr::UNSPECIFIED.into()))
    }

    /// Where the request came from. With trusted proxies, the API is behind another one, which adds
    /// the address of its own connection to the end of `X-Forwarded-For`.
    fn sender(&self, request: &Request) -> Option<IpAddr> {
        let forwarded = || {
            let headers = request.headers().get_all("x-forwarded-for");
            let last = headers.iter().next_back()?.to_str().ok()?;
            last.rsplit(',').next()?.trim().parse().ok()
        };
        let connection = || request.extensions().get::<ConnectInfo<SocketAddr>>();
        let forwarded = if self.trusted.is_empty() {
            None
        } else {
            forwarded()
        };
        forwarded.or_else(|| connection().map(|info| info.0.ip()))
    }

    fn trusts(&self, sender: Option<IpAddr>) -> bool {
        self.trusted.is_empty()
            || sender.is_some_and(|address| {
                let address = address.to_canonical();
                self.trusted
                    .iter()
                    .any(|network| network.contains(&address))
            })
    }

    /// Counts a request at `now`. The error is how long the client has to wait.
    fn count(&self, client: IpAddr, now: Instant) -> Result<(), Duration> {
        let mut clients = self
            .recovered_at
            .lock()
            .unwrap_or_else(PoisonError::into_inner);
        if clients.len() > CLEANUP_ABOVE {
            clients.retain(|_, recovered_at| *recovered_at > now);
        }
        let recovered_at = clients.entry(client).or_insert(now);
        let next = (*recovered_at).max(now) + INTERVAL;
        let wait = next.saturating_duration_since(now + INTERVAL * BURST);
        if wait.is_zero() {
            *recovered_at = next;
            Ok(())
        } else {
            Err(wait)
        }
    }
}

/// Reads addresses and networks such as `172.20.0.0/16`, separated by commas.
pub fn parse_networks(text: &str) -> Result<Vec<IpNet>, AddrParseError> {
    text.split(',')
        .map(str::trim)
        .filter(|part| !part.is_empty())
        .map(|part| {
            part.parse()
                .or_else(|error| part.parse::<IpAddr>().map(IpNet::from).map_err(|_| error))
        })
        .collect()
}

/// The address, or for IPv6 the network that one client usually has.
fn network(address: IpAddr) -> IpAddr {
    match address.to_canonical() {
        IpAddr::V6(address) => Ipv6Addr::from_bits(address.to_bits() & (u128::MAX << 64)).into(),
        v4 @ IpAddr::V4(_) => v4,
    }
}

/// Refuses a request when its client sent too many.
pub async fn limit(
    State(state): State<AppState>,
    request: Request,
    next: Next,
) -> Result<Response, Error> {
    let client = state.token_limit.client(&request);
    state
        .token_limit
        .count(client, Instant::now())
        .map_err(Error::TooManyRequests)?;
    Ok(next.run(request).await)
}

#[cfg(test)]
mod tests {
    use super::*;

    const CLIENT: IpAddr = IpAddr::V4(Ipv4Addr::new(192, 0, 2, 1));

    #[test]
    fn a_client_gets_a_burst_and_then_one_request_per_interval() {
        let limit = RateLimit::default();
        let start = Instant::now();
        for _ in 0..BURST {
            assert_eq!(limit.count(CLIENT, start), Ok(()));
        }
        assert_eq!(limit.count(CLIENT, start), Err(INTERVAL));
        // Being refused does not make the wait longer.
        let half = start + INTERVAL / 2;
        assert_eq!(limit.count(CLIENT, half), Err(INTERVAL / 2));
        assert_eq!(limit.count(CLIENT, start + INTERVAL), Ok(()));
        assert_eq!(limit.count(CLIENT, start + INTERVAL), Err(INTERVAL));

        let other = Ipv4Addr::new(192, 0, 2, 2).into();
        assert_eq!(limit.count(other, start), Ok(()));
    }

    #[test]
    fn clients_that_recovered_are_forgotten() {
        let limit = RateLimit::default();
        let start = Instant::now();
        for client in 0..=u32::try_from(CLEANUP_ABOVE).unwrap() {
            let address = Ipv4Addr::from_bits(client).into();
            assert_eq!(limit.count(address, start), Ok(()));
        }
        assert_eq!(limit.count(CLIENT, start + INTERVAL), Ok(()));
        assert_eq!(limit.recovered_at.lock().unwrap().len(), 1);
    }

    #[test]
    fn an_ipv6_network_is_one_client() {
        let network_of = |address: &str| network(address.parse().unwrap());
        assert_eq!(network_of("2001:db8::1"), network_of("2001:db8::ffff:1"));
        assert_ne!(network_of("2001:db8::1"), network_of("2001:db8:0:1::1"));
        assert_eq!(network_of("::ffff:192.0.2.1"), CLIENT);
    }

    #[test]
    fn the_header_counts_only_when_it_is_configured() {
        let request = |value: &str| {
            Request::builder()
                .header("CF-Connecting-IP", value)
                .extension(ConnectInfo(SocketAddr::new(CLIENT, 1234)))
                .body(axum::body::Body::empty())
                .unwrap()
        };
        let limit = RateLimit::default();
        assert_eq!(limit.client(&request("198.51.100.7")), CLIENT);

        let limit = RateLimit::new(Some(HeaderName::from_static("cf-connecting-ip")), vec![]);
        let expected: IpAddr = Ipv4Addr::new(198, 51, 100, 7).into();
        assert_eq!(limit.client(&request("198.51.100.7")), expected);
        assert_eq!(limit.client(&request("nonsense")), CLIENT);
    }

    #[test]
    fn the_header_counts_only_from_a_trusted_proxy() {
        let header = HeaderName::from_static("cf-connecting-ip");
        let trusted = parse_networks("172.20.0.5, 10.1.0.0/16").unwrap();
        let limit = RateLimit::new(Some(header), trusted);
        let client = |forwarded: &[&str]| {
            let mut request = Request::builder()
                .header("CF-Connecting-IP", "198.51.100.7")
                .extension(ConnectInfo(SocketAddr::new(CLIENT, 1234)));
            for value in forwarded {
                request = request.header("X-Forwarded-For", *value);
            }
            let request = request.body(axum::body::Body::empty()).unwrap();
            limit.client(&request).to_string()
        };
        assert_eq!(client(&["172.20.0.5"]), "198.51.100.7");
        assert_eq!(client(&["203.0.113.9, 10.1.2.3"]), "198.51.100.7");
        assert_eq!(client(&["192.168.1.20"]), "192.168.1.20");
        // Only the last address is from the proxy; the client can make up the others.
        assert_eq!(client(&["172.20.0.5, 192.168.1.20"]), "192.168.1.20");
        assert_eq!(client(&["172.20.0.5", "192.168.1.20"]), "192.168.1.20");
        assert_eq!(client(&[]), CLIENT.to_string());
    }

    #[test]
    fn networks_are_read_or_refused() {
        assert_eq!(parse_networks(" ").unwrap(), []);
        assert_eq!(parse_networks("fd00::/8,").unwrap().len(), 1);
        assert!(parse_networks("tunnel").is_err());
    }
}
