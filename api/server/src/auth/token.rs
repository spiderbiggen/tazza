//! Device tokens: 32 random bytes, handed out once. Only their SHA-256 hash is stored, which is
//! enough because the token itself is high entropy.

use base64::Engine;
use base64::engine::general_purpose::URL_SAFE_NO_PAD;
use sha2::{Digest, Sha256};
use std::time::Duration;

/// Marks a token as one of ours, which helps secret scanners and humans.
const PREFIX: &str = "tzz_";

/// How long the login of a browser lasts after the last visit.
pub const BROWSER_LIFETIME: Duration = Duration::from_hours(30 * 24);

/// Makes a new random token.
#[must_use]
pub fn generate() -> String {
    let mut bytes = [0u8; 32];
    rand::fill(&mut bytes);
    format!("{PREFIX}{}", URL_SAFE_NO_PAD.encode(bytes))
}

/// The hash under which a token is stored and looked up.
#[must_use]
pub fn hash(token: &str) -> Vec<u8> {
    Sha256::digest(token.as_bytes()).to_vec()
}

/// The token in an `Authorization` header value. The `Bearer` scheme is case-insensitive.
#[must_use]
pub fn from_authorization(value: &str) -> Option<&str> {
    let (scheme, token) = value.split_once(' ')?;
    let token = token.trim();
    (scheme.eq_ignore_ascii_case("bearer") && !token.is_empty()).then_some(token)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn tokens_are_unique_and_prefixed() {
        let (a, b) = (generate(), generate());
        assert!(a.starts_with(PREFIX));
        assert_ne!(a, b);
    }

    #[test]
    fn hashing_is_stable_and_not_the_token() {
        let token = generate();
        assert_eq!(hash(&token), hash(&token));
        assert_ne!(hash(&token), token.as_bytes());
        assert_eq!(hash(&token).len(), 32);
    }

    #[test]
    fn the_bearer_scheme_is_case_insensitive() {
        assert_eq!(from_authorization("Bearer abc"), Some("abc"));
        assert_eq!(from_authorization("bearer abc"), Some("abc"));
        assert_eq!(from_authorization("BEARER  abc "), Some("abc"));
    }

    #[test]
    fn other_schemes_and_empty_tokens_are_rejected() {
        assert_eq!(from_authorization("Basic abc"), None);
        assert_eq!(from_authorization("Bearer "), None);
        assert_eq!(from_authorization("abc"), None);
    }
}
