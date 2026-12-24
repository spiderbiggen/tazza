//! Photos of beans and roasters.

use crate::application::Edit;
use crate::application::catalog::{self, CatalogError, CatalogKind};
use crate::auth::SessionUser;
use crate::images::{Images, ProcessError, Size};
use data::models::{Image, ImageFields};
use data::{Pool, Uuid};
use sha2::{Digest, Sha256};
use tracing::{error, instrument};

#[derive(thiserror::Error, Debug)]
pub enum ImageError {
    #[error(transparent)]
    Process(#[from] ProcessError),
    #[error("Not found")]
    NotFound,
    #[error("could not keep or read the files: {0}")]
    Store(#[from] std::io::Error),
    #[error(transparent)]
    Data(data::Error),
}

impl From<data::Error> for ImageError {
    fn from(error: data::Error) -> Self {
        match error {
            data::Error::NotFound => Self::NotFound,
            error => Self::Data(error),
        }
    }
}

/// What an upload did.
#[derive(Debug)]
pub enum Upload {
    Created(Image),
    /// The same file was uploaded before.
    Existing(Image),
}

impl Upload {
    pub fn id(&self) -> Uuid {
        match self {
            Self::Created(image) | Self::Existing(image) => image.id,
        }
    }
}

/// Stores a photo, unless the same file was uploaded before.
#[instrument(name = "application.images.upload", skip_all, fields(user_id = %user.id, bytes = file.len()))]
pub async fn upload(
    pool: &Pool,
    images: &Images,
    user: &SessionUser,
    file: Vec<u8>,
) -> Result<Upload, ImageError> {
    let sha256: [u8; 32] = Sha256::digest(&file).into();
    match data::images::find(pool, &sha256).await {
        Ok(image) => return Ok(Upload::Existing(image)),
        Err(data::Error::NotFound) => {}
        Err(error) => return Err(error.into()),
    }

    let variants = images.process(file).await?;
    let fields = ImageFields {
        sha256,
        width: i32::try_from(variants.width).unwrap_or(i32::MAX),
        height: i32::try_from(variants.height).unwrap_or(i32::MAX),
    };
    let id = Uuid::now_v7();
    // The files go first, so there is never a row without them.
    let stored = match images.save(id, &variants).await {
        Ok(()) => data::images::insert(pool, id, user.id, &fields)
            .await
            .map_err(Into::into),
        Err(error) => Err(ImageError::Store(error)),
    };
    if !matches!(stored, Ok(true)) {
        remove_files(images, id).await;
    }
    let created = stored?;
    let image = data::images::find(pool, &sha256).await?;
    Ok(if created {
        Upload::Created(image)
    } else {
        // Someone uploaded the same file in the meantime.
        Upload::Existing(image)
    })
}

/// Whether anyone may see the photo, also without a login.
#[instrument(name = "application.images.is_public", skip_all, fields(image_id = %id))]
pub async fn is_public(pool: &Pool, id: Uuid) -> Result<bool, ImageError> {
    Ok(data::images::is_public(pool, id).await?)
}

/// The file of a photo that exists.
#[instrument(name = "application.images.load", skip_all, fields(image_id = %id, ?size))]
pub async fn load(images: &Images, id: Uuid, size: Size) -> Result<Vec<u8>, ImageError> {
    Ok(images.load(id, size).await?)
}

/// Deletes a photo by the rules for shared rows, see [`catalog::delete`], and then its files.
#[instrument(name = "application.images.delete", skip_all, fields(image_id = %id, user_id = %user.id))]
pub async fn delete(
    pool: &Pool,
    images: &Images,
    user: &SessionUser,
    id: Uuid,
) -> Result<(), CatalogError> {
    let edit = Edit {
        user: *user,
        made_at: None,
    };
    catalog::delete(pool, &edit, CatalogKind::Image, id).await?;
    remove_files(images, id).await;
    Ok(())
}

/// Nothing refers to these files, so one that stays behind only takes space.
async fn remove_files(images: &Images, id: Uuid) {
    if let Err(error) = images.remove(id).await {
        error!("could not remove the files of image {id}: {error}");
    }
}
