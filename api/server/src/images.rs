//! Photos: turning an upload into the sizes that are kept, and keeping those. Part of the inner
//! layers: this module must not know about the transport, see `layering.rs`.

use data::Uuid;
use std::io;
use tokio::sync::Semaphore;

pub mod archive;
pub mod store;
pub mod variants;

use store::ImageStore;
use variants::Variants;

/// The sizes in which a photo is kept.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
pub enum Size {
    Thumb,
    Full,
}

impl Size {
    pub const ALL: [Self; 2] = [Self::Thumb, Self::Full];

    /// The most pixels on the longest side.
    fn max_side(self) -> u32 {
        match self {
            Self::Thumb => 256,
            Self::Full => 1024,
        }
    }
}

#[derive(thiserror::Error, Debug)]
pub enum ProcessError {
    #[error("only JPEG, PNG and WebP images are accepted")]
    Unsupported,
    #[error("the image cannot be read")]
    Broken,
    #[error("the image has too many pixels")]
    TooManyPixels,
    #[error("could not encode the image")]
    Encode,
    #[error("the image worker failed")]
    Worker,
}

/// Processes and keeps photos.
///
/// Decoding takes much memory, so it runs on the blocking pool with a cap on how many run at once.
pub struct Images {
    permits: Semaphore,
    store: Box<dyn ImageStore>,
}

impl Images {
    #[must_use]
    pub fn new(max_concurrent: usize, store: Box<dyn ImageStore>) -> Self {
        Self {
            permits: Semaphore::new(max_concurrent),
            store,
        }
    }

    /// Makes the sizes to keep from an uploaded file.
    pub async fn process(&self, file: Vec<u8>) -> Result<Variants, ProcessError> {
        let _permit = self
            .permits
            .acquire()
            .await
            .map_err(|_| ProcessError::Worker)?;
        tokio::task::spawn_blocking(move || variants::make(&file))
            .await
            .map_err(|_| ProcessError::Worker)?
    }

    /// Keeps every size under this `id`.
    pub async fn save(&self, id: Uuid, variants: &Variants) -> io::Result<()> {
        self.store.write(id, Size::Thumb, &variants.thumb).await?;
        self.store.write(id, Size::Full, &variants.full).await
    }

    pub async fn load(&self, id: Uuid, size: Size) -> io::Result<Vec<u8>> {
        self.store.read(id, size).await
    }

    /// Removes every size. One that is not there is not an error.
    pub async fn remove(&self, id: Uuid) -> io::Result<()> {
        for size in Size::ALL {
            self.store.remove(id, size).await?;
        }
        Ok(())
    }
}
