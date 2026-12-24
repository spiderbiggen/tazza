//! Importing the beans of a shop: a preview that saves nothing, and then what the user chose from it.

use crate::application::catalog::CatalogError;
use crate::application::images::{self, Upload};
use crate::auth::SessionUser;
use crate::images::Images;
use crate::shopify::products::{self, ProductBean};
use crate::shopify::web::{FetchError, Web};
use data::models::{Bean, BeanFields, BeanFilter, Roaster, RoasterFields, RowFilter};
use data::{Pool, Uuid};
use futures_util::{StreamExt, stream};
use reqwest::Url;
use std::collections::{HashMap, HashSet};
use std::sync::{Arc, Mutex, PoisonError};
use std::time::{Duration, Instant};
use tracing::{instrument, warn};

/// The largest feed. 250 products with long descriptions stay well below it.
const MAX_FEED: usize = 10 * 1024 * 1024;

const MAX_PHOTO: usize = 10 * 1024 * 1024;

/// The most beans to save at once, because their photos are downloaded while the client waits.
const MAX_BEANS: usize = 50;

const DOWNLOADS_AT_ONCE: usize = 4;

/// How long a preview can be used.
const LIFETIME: Duration = Duration::from_hours(1);

#[derive(thiserror::Error, Debug)]
pub enum ImportError {
    #[error("{0}")]
    Invalid(&'static str),
    #[error("there is no such preview")]
    NotFound,
    #[error(transparent)]
    Fetch(FetchError),
    #[error(transparent)]
    Catalog(#[from] CatalogError),
}

impl From<data::Error> for ImportError {
    fn from(error: data::Error) -> Self {
        Self::Catalog(error.into())
    }
}

/// What a shop has to import. Nothing of it is saved.
#[derive(Debug)]
pub struct Preview {
    pub id: Uuid,
    pub roaster_name: String,
    /// The roaster with that name, if the catalog has it.
    pub roaster_id: Option<Uuid>,
    /// The address of the shop.
    pub website: String,
    pub beans: Vec<PreviewBean>,
    /// False when the shop has more products than were read.
    pub is_complete: bool,
}

#[derive(Debug)]
pub struct PreviewBean {
    /// The id that the bean gets when it is saved, so saving it twice adds it once.
    pub id: Uuid,
    pub bean: ProductBean,
    /// The bean with the same name of the same roaster, if the catalog has it.
    pub existing_id: Option<Uuid>,
}

/// The last preview of each user, in memory.
#[derive(Default)]
pub struct Previews(Mutex<HashMap<Uuid, (Instant, Arc<Preview>)>>);

impl Previews {
    fn keep(&self, user_id: Uuid, preview: Arc<Preview>) {
        let mut previews = self.0.lock().unwrap_or_else(PoisonError::into_inner);
        previews.retain(|_, (made, _)| made.elapsed() < LIFETIME);
        previews.insert(user_id, (Instant::now(), preview));
    }

    fn find(&self, user_id: Uuid, id: Uuid) -> Option<Arc<Preview>> {
        let previews = self.0.lock().unwrap_or_else(PoisonError::into_inner);
        previews
            .get(&user_id)
            .filter(|(made, preview)| preview.id == id && made.elapsed() < LIFETIME)
            .map(|(_, preview)| Arc::clone(preview))
    }
}

/// Reads the shop at the `address` that the user entered.
#[instrument(name = "application.imports.preview", skip_all, fields(user_id = %user.id))]
pub async fn preview(
    pool: &Pool,
    web: &dyn Web,
    previews: &Previews,
    user: &SessionUser,
    address: &str,
) -> Result<Arc<Preview>, ImportError> {
    let url = products::feed_url(address)
        .ok_or(ImportError::Invalid("url has to be the address of a shop"))?;
    let host = url.domain().unwrap_or_default().to_owned();
    const NO_FEED: ImportError = ImportError::Invalid("there is no Shopify shop at this address");
    let feed = web.get(url, MAX_FEED).await.map_err(|error| match error {
        FetchError::NotFound => NO_FEED,
        error => ImportError::Fetch(error),
    })?;
    let products = products::parse(&feed).ok_or(NO_FEED)?;

    let roaster_name = products.vendor.unwrap_or_else(|| host.clone());
    let roaster = find_roaster(
        data::roasters::list(pool, &RowFilter::default()).await?,
        &roaster_name,
    );
    let roaster_id = roaster.map(|roaster| roaster.id);
    let known: HashMap<String, Uuid> = match roaster_id {
        Some(_) => {
            let filter = BeanFilter {
                roaster_id,
                ..BeanFilter::default()
            };
            let beans = data::beans::list(pool, &filter).await?;
            beans
                .into_iter()
                .map(|bean| (key(&bean.name), bean.id))
                .collect()
        }
        None => HashMap::new(),
    };
    let preview = Arc::new(Preview {
        id: Uuid::now_v7(),
        roaster_name,
        roaster_id,
        website: format!("https://{host}"),
        beans: products
            .beans
            .into_iter()
            .map(|bean| PreviewBean {
                id: Uuid::now_v7(),
                existing_id: known.get(&key(&bean.name)).copied(),
                bean,
            })
            .collect(),
        is_complete: products.is_complete,
    });
    previews.keep(user.id, Arc::clone(&preview));
    Ok(preview)
}

/// What the user chose from a preview.
#[derive(Debug)]
pub struct Selection {
    pub preview_id: Uuid,
    /// Replaces the name in the preview, which is only a guess.
    pub roaster_name: Option<String>,
    pub bean_ids: HashSet<Uuid>,
}

/// Saves the chosen beans with their photos, and their roaster when it is new. Beans that were saved
/// before stay as they are.
#[instrument(name = "application.imports.commit", skip_all, fields(user_id = %user.id, beans = selection.bean_ids.len()))]
pub async fn commit(
    pool: &Pool,
    web: &dyn Web,
    images: &Images,
    previews: &Previews,
    user: &SessionUser,
    selection: Selection,
) -> Result<Vec<Bean>, ImportError> {
    let preview = previews
        .find(user.id, selection.preview_id)
        .ok_or(ImportError::NotFound)?;
    let chosen: Vec<&PreviewBean> = preview
        .beans
        .iter()
        .filter(|bean| selection.bean_ids.contains(&bean.id))
        .collect();
    if chosen.is_empty() || chosen.len() != selection.bean_ids.len() {
        return Err(ImportError::Invalid("bean_ids has to be from the preview"));
    }
    if chosen.len() > MAX_BEANS {
        return Err(ImportError::Invalid("at most 50 beans at a time"));
    }
    let name = selection.roaster_name.as_deref();
    let roaster_name = name.unwrap_or(&preview.roaster_name).trim();
    if roaster_name.is_empty() {
        return Err(ImportError::Invalid("roaster_name is required"));
    }

    let addresses: Vec<Option<Url>> = chosen
        .iter()
        .map(|chosen| chosen.bean.photo.clone())
        .collect();
    let photos: Vec<Option<Upload>> = stream::iter(addresses)
        .map(|address| download_photo(pool, web, images, user, address))
        .buffered(DOWNLOADS_AT_ONCE)
        .collect()
        .await;
    let photo_ids: Vec<Option<Uuid>> = photos
        .iter()
        .map(|photo| photo.as_ref().map(Upload::id))
        .collect();
    let saved = save(
        pool,
        user,
        roaster_name,
        &preview.website,
        chosen.into_iter().zip(photo_ids),
    )
    .await;
    // Photos that no bean shows, because saving failed or the bean was already there.
    let shown: HashSet<Uuid> = saved
        .iter()
        .flatten()
        .filter_map(|bean| bean.image_id)
        .collect();
    for photo in photos.into_iter().flatten() {
        if let Upload::Created(image) = photo
            && !shown.contains(&image.id)
            && let Err(error) = images::delete(pool, images, user, image.id).await
        {
            warn!("could not delete the unused image {}: {error}", image.id);
        }
    }
    saved
}

/// Saves everything or nothing.
async fn save(
    pool: &Pool,
    user: &SessionUser,
    roaster_name: &str,
    website: &str,
    beans: impl Iterator<Item = (&PreviewBean, Option<Uuid>)>,
) -> Result<Vec<Bean>, ImportError> {
    let mut transaction = data::begin(pool).await?;
    let roasters = data::roasters::list(&mut *transaction, &RowFilter::default()).await?;
    let roaster_id = if let Some(roaster) = find_roaster(roasters, roaster_name) {
        roaster.id
    } else {
        let id = Uuid::now_v7();
        let fields = RoasterFields {
            name: roaster_name.to_owned(),
            country: None,
            website: Some(website.to_owned()),
            logo_image_id: None,
        };
        data::roasters::insert(&mut *transaction, id, user.id, &fields).await?;
        id
    };
    let mut saved = Vec::new();
    for (PreviewBean { id, bean, .. }, image_id) in beans {
        let fields = BeanFields {
            roaster_id: Some(roaster_id),
            name: bean.name.clone(),
            origin_country: bean.origin_country.clone(),
            process: bean.process.clone(),
            variety: bean.variety.clone(),
            roast_level: bean.roast_level.clone(),
            flavor_notes: bean.flavor_notes.clone(),
            is_blend: bean.is_blend,
            barcode: None,
            image_id,
        };
        data::beans::insert(&mut *transaction, *id, user.id, &fields).await?;
        match data::beans::get(&mut *transaction, *id).await {
            Ok(bean) => saved.push(bean),
            // It was saved and deleted before.
            Err(data::Error::NotFound) => {}
            Err(error) => return Err(error.into()),
        }
    }
    data::commit(transaction).await?;
    Ok(saved)
}

/// The photo at the `address`, or `None` when there is none or it cannot be used.
async fn download_photo(
    pool: &Pool,
    web: &dyn Web,
    images: &Images,
    user: &SessionUser,
    address: Option<Url>,
) -> Option<Upload> {
    let file = match web.get(address?, MAX_PHOTO).await {
        Ok(file) => file,
        Err(error) => {
            warn!("could not download the photo of a bean: {error}");
            return None;
        }
    };
    images::upload(pool, images, user, file)
        .await
        .inspect_err(|error| warn!("could not use the photo of a bean: {error}"))
        .ok()
}

fn key(name: &str) -> String {
    name.trim().to_lowercase()
}

fn find_roaster(roasters: Vec<Roaster>, name: &str) -> Option<Roaster> {
    let name = key(name);
    roasters
        .into_iter()
        .find(|roaster| key(&roaster.name) == name)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn only_the_last_preview_of_a_user_can_be_found() {
        let preview = || {
            Arc::new(Preview {
                id: Uuid::now_v7(),
                roaster_name: "Kiln".into(),
                roaster_id: None,
                website: "https://kiln.example".into(),
                beans: Vec::new(),
                is_complete: true,
            })
        };
        let (previews, user, other) = (Previews::default(), Uuid::now_v7(), Uuid::now_v7());
        let (first, second) = (preview(), preview());

        previews.keep(user, Arc::clone(&first));
        assert!(previews.find(user, first.id).is_some());
        assert!(previews.find(other, first.id).is_none());
        previews.keep(user, Arc::clone(&second));

        assert!(previews.find(user, first.id).is_none());
        assert!(previews.find(user, second.id).is_some());
    }
}
