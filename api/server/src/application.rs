//! The workflows behind the endpoints. Part of the inner layers: no axum and no status codes,
//! see `layering.rs`.

pub mod auth;
pub mod catalog;

/// What a write to a client-made id did. The row is as stored afterwards.
#[derive(Debug)]
pub enum Put<T> {
    Created(T),
    Replaced(T),
}
