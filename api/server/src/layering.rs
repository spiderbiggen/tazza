//! Guards the dependency direction of the service: `http` depends on `application`, which depends
//! on `auth`, `images`, `shopify` and `data`, and never the other way around.
//!
//! The application layer and the helpers it uses must not know about the transport. That keeps their
//! errors and results independent of how a request arrives, and lets `http` decide how failures
//! are presented.

use std::fs;
use std::path::{Path, PathBuf};

/// What the inner layers must not mention. `crate::Error` is the error type of the http layer.
const FORBIDDEN: &[&str] = &[
    "axum",
    "StatusCode",
    "crate::http",
    "crate::error",
    "crate::Error",
];

/// The source of the layers that must stay free of the transport.
const INNER_LAYERS: &[&str] = &[
    "application",
    "application.rs",
    "auth",
    "auth.rs",
    "images",
    "images.rs",
    "shopify",
    "shopify.rs",
];

fn rust_files(path: &Path, files: &mut Vec<PathBuf>) {
    if path.is_dir() {
        for entry in fs::read_dir(path).unwrap() {
            rust_files(&entry.unwrap().path(), files);
        }
    } else if path.extension().is_some_and(|extension| extension == "rs") {
        files.push(path.to_path_buf());
    }
}

#[test]
fn inner_layers_do_not_depend_on_the_http_layer() {
    let src = Path::new(env!("CARGO_MANIFEST_DIR")).join("src");
    let mut files = Vec::new();
    for layer in INNER_LAYERS {
        rust_files(&src.join(layer), &mut files);
    }
    assert!(
        !files.is_empty(),
        "no source files found in the inner layers"
    );

    let mut violations = Vec::new();
    for file in files {
        let source = fs::read_to_string(&file).unwrap();
        for (number, line) in source.lines().enumerate() {
            if line.trim_start().starts_with("//") {
                continue;
            }
            for word in FORBIDDEN {
                if line.contains(word) {
                    violations.push(format!("{}:{}: {line}", file.display(), number + 1));
                }
            }
        }
    }
    assert!(
        violations.is_empty(),
        "the inner layers must not depend on the http layer:\n{}",
        violations.join("\n")
    );
}
