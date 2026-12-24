//! Where the files of photos are kept.

use super::Size;
use async_trait::async_trait;
use data::Uuid;
use std::io;
use std::path::PathBuf;
use tokio::fs;

/// Keeps the files of photos. A photo never changes, so a file is written once.
#[async_trait]
pub trait ImageStore: Send + Sync {
    async fn write(&self, id: Uuid, size: Size, file: &[u8]) -> io::Result<()>;

    async fn read(&self, id: Uuid, size: Size) -> io::Result<Vec<u8>>;

    /// Removes a file, if it is there.
    async fn remove(&self, id: Uuid, size: Size) -> io::Result<()>;
}

/// Keeps the files in a folder on the local disk.
pub struct LocalStore {
    folder: PathBuf,
}

impl LocalStore {
    /// Uses `folder`, and makes it when it is not there. Fails when it cannot be written to.
    pub async fn open(folder: PathBuf) -> io::Result<Self> {
        fs::create_dir_all(&folder).await?;
        let probe = folder.join(".writable");
        fs::write(&probe, []).await?;
        fs::remove_file(&probe).await?;
        Ok(Self { folder })
    }

    fn path(&self, id: Uuid, size: Size) -> PathBuf {
        let size = match size {
            Size::Thumb => "thumb",
            Size::Full => "full",
        };
        self.folder.join(format!("{id}-{size}.webp"))
    }
}

#[async_trait]
impl ImageStore for LocalStore {
    async fn write(&self, id: Uuid, size: Size, file: &[u8]) -> io::Result<()> {
        let path = self.path(id, size);
        // Renaming is atomic, so a crash never leaves half a photo under its real name.
        let partial = path.with_extension("partial");
        fs::write(&partial, file).await?;
        fs::rename(&partial, &path).await
    }

    async fn read(&self, id: Uuid, size: Size) -> io::Result<Vec<u8>> {
        fs::read(self.path(id, size)).await
    }

    async fn remove(&self, id: Uuid, size: Size) -> io::Result<()> {
        match fs::remove_file(self.path(id, size)).await {
            Err(error) if error.kind() == io::ErrorKind::NotFound => Ok(()),
            result => result,
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[tokio::test]
    async fn a_file_is_kept_until_it_is_removed() {
        let folder = std::env::temp_dir().join(format!("tazza-{}", Uuid::now_v7()));
        let store = LocalStore::open(folder.join("images")).await.unwrap();
        let id = Uuid::now_v7();
        store.write(id, Size::Thumb, b"small").await.unwrap();
        store.write(id, Size::Full, b"large").await.unwrap();

        // Another start of the server.
        let store = LocalStore::open(folder.join("images")).await.unwrap();
        assert_eq!(store.read(id, Size::Thumb).await.unwrap(), b"small");
        assert_eq!(store.read(id, Size::Full).await.unwrap(), b"large");

        store.remove(id, Size::Thumb).await.unwrap();
        store.remove(id, Size::Thumb).await.unwrap();
        let error = store.read(id, Size::Thumb).await.unwrap_err();
        assert_eq!(error.kind(), io::ErrorKind::NotFound);
        assert_eq!(store.read(id, Size::Full).await.unwrap(), b"large");
        std::fs::remove_dir_all(folder).unwrap();
    }

    #[tokio::test]
    async fn a_folder_that_cannot_be_made_is_an_error() {
        let file = std::env::temp_dir().join(format!("tazza-{}", Uuid::now_v7()));
        std::fs::write(&file, []).unwrap();

        assert!(LocalStore::open(file.join("images")).await.is_err());

        std::fs::remove_file(file).unwrap();
    }
}
