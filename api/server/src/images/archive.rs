//! Photos together in one zip file.

use super::Images;
use super::Size;
use data::Uuid;
use futures_util::stream::{Stream, try_unfold};
use std::io::{self, Write};
use std::sync::{Arc, Mutex, PoisonError};
use tracing::warn;
use zip::write::{SimpleFileOptions, StreamWriter};
use zip::{CompressionMethod, ZipWriter};

/// What the zip writer wrote and is not sent yet.
#[derive(Clone, Default)]
struct Buffer(Arc<Mutex<Vec<u8>>>);

impl Buffer {
    fn take(&self) -> Vec<u8> {
        std::mem::take(&mut *self.0.lock().unwrap_or_else(PoisonError::into_inner))
    }
}

impl Write for Buffer {
    fn write(&mut self, bytes: &[u8]) -> io::Result<usize> {
        let mut buffer = self.0.lock().unwrap_or_else(PoisonError::into_inner);
        buffer.extend_from_slice(bytes);
        Ok(bytes.len())
    }

    fn flush(&mut self) -> io::Result<()> {
        Ok(())
    }
}

struct Archive {
    images: Arc<Images>,
    ids: std::vec::IntoIter<Uuid>,
    buffer: Buffer,
    zip: ZipWriter<StreamWriter<Buffer>>,
}

/// A zip with the full size of the photos `ids`, in parts, so only one photo at a time is in memory.
/// One whose file is missing is left out.
pub fn archive(images: Arc<Images>, ids: Vec<Uuid>) -> impl Stream<Item = io::Result<Vec<u8>>> {
    let buffer = Buffer::default();
    let start = Archive {
        images,
        ids: ids.into_iter(),
        zip: ZipWriter::new_stream(buffer.clone()),
        buffer,
    };
    try_unfold(Some(start), |archive| async {
        let Some(mut archive) = archive else {
            return Ok(None);
        };
        while let Some(id) = archive.ids.next() {
            match archive.images.load(id, Size::Full).await {
                Ok(file) => {
                    // WebP is compressed already.
                    let options =
                        SimpleFileOptions::default().compression_method(CompressionMethod::Stored);
                    archive.zip.start_file(format!("{id}.webp"), options)?;
                    archive.zip.write_all(&file)?;
                    return Ok(Some((archive.buffer.take(), Some(archive))));
                }
                Err(error) if error.kind() == io::ErrorKind::NotFound => {
                    warn!(image_id = %id, "the file of a photo is missing");
                }
                Err(error) => return Err(error),
            }
        }
        let Archive { zip, buffer, .. } = archive;
        zip.finish()?;
        Ok(Some((buffer.take(), None)))
    })
}
