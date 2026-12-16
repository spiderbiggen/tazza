//! Password hashing with Argon2id.
//!
//! Hashing is slow and takes about 19 MiB each, so it runs on the blocking pool and at most
//! `max_concurrent` at a time. That bounds the memory a burst of logins can use.

use argon2::Argon2;
use argon2::password_hash::PasswordHasher;
use argon2::password_hash::PasswordVerifier;
use argon2::password_hash::phc::PasswordHash;
use tokio::sync::Semaphore;

#[derive(thiserror::Error, Debug)]
pub enum PasswordError {
    #[error("could not hash the password")]
    Hash,
    #[error("the password worker failed")]
    Worker,
}

/// Hashes and checks passwords with a cap on concurrent work.
pub struct Passwords {
    permits: Semaphore,
    /// Checked when the username is unknown, so response time does not reveal which usernames
    /// exist.
    dummy_hash: String,
}

fn hash_now(password: &str) -> Result<String, PasswordError> {
    Argon2::default()
        .hash_password(password.as_bytes())
        .map(|hash| hash.to_string())
        .map_err(|_| PasswordError::Hash)
}

fn matches_now(password: &str, hash: &str) -> bool {
    PasswordHash::new(hash).is_ok_and(|hash| {
        Argon2::default()
            .verify_password(password.as_bytes(), &hash)
            .is_ok()
    })
}

impl Passwords {
    pub fn new(max_concurrent: usize) -> Result<Self, PasswordError> {
        Ok(Self {
            permits: Semaphore::new(max_concurrent),
            dummy_hash: hash_now("tazza-dummy-password")?,
        })
    }

    /// Hashes `password` into a PHC string.
    pub async fn hash(&self, password: String) -> Result<String, PasswordError> {
        let _permit = self
            .permits
            .acquire()
            .await
            .map_err(|_| PasswordError::Worker)?;
        tokio::task::spawn_blocking(move || hash_now(&password))
            .await
            .map_err(|_| PasswordError::Worker)?
    }

    /// Whether `password` matches `hash`. Without a `hash` (no such user) it still does the work
    /// of a check, against a dummy hash, and answers `false`.
    pub async fn verify(
        &self,
        password: String,
        hash: Option<String>,
    ) -> Result<bool, PasswordError> {
        let _permit = self
            .permits
            .acquire()
            .await
            .map_err(|_| PasswordError::Worker)?;
        let known = hash.is_some();
        let hash = hash.unwrap_or_else(|| self.dummy_hash.clone());
        let matched = tokio::task::spawn_blocking(move || matches_now(&password, &hash))
            .await
            .map_err(|_| PasswordError::Worker)?;
        Ok(known && matched)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[tokio::test]
    async fn a_password_matches_its_own_hash_only() {
        let passwords = Passwords::new(2).unwrap();
        let hash = passwords.hash("correct horse".to_owned()).await.unwrap();
        assert!(
            passwords
                .verify("correct horse".to_owned(), Some(hash.clone()))
                .await
                .unwrap()
        );
        assert!(
            !passwords
                .verify("wrong".to_owned(), Some(hash))
                .await
                .unwrap()
        );
    }

    #[tokio::test]
    async fn an_unknown_user_never_matches() {
        let passwords = Passwords::new(2).unwrap();
        assert!(
            !passwords
                .verify("tazza-dummy-password".to_owned(), None)
                .await
                .unwrap()
        );
    }

    #[tokio::test]
    async fn a_malformed_stored_hash_never_matches() {
        let passwords = Passwords::new(2).unwrap();
        assert!(
            !passwords
                .verify("x".to_owned(), Some("not a hash".to_owned()))
                .await
                .unwrap()
        );
    }
}
