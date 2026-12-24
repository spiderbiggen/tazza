//! Reads the products of a Shopify shop. Part of the inner layers: this module must not know about
//! the transport, see `layering.rs`.

pub mod products;
pub mod web;
