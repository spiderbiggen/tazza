use crate::AppState;
use crate::application::imports::{self, Selection};
use crate::error::{Error, ErrorBody};
use crate::http::beans::Bean;
use crate::http::session::Session;
use axum::Json;
use axum::extract::{Path, State};
use serde::{Deserialize, Serialize};
use std::collections::HashSet;
use utoipa::ToSchema;
use uuid::Uuid;

#[derive(Deserialize, ToSchema)]
pub struct ShopifyImport {
    /// The address of a shop on Shopify, or of one of its collections.
    url: String,
}

/// What a shop has to import. Nothing of it is saved.
#[derive(Serialize, ToSchema)]
pub struct ImportPreview {
    /// For `POST /api/v1/imports/shopify/{id}/commit`, within an hour and before another preview.
    id: Uuid,
    /// The best guess at the name of the roaster.
    roaster_name: String,
    /// The roaster with that name, when the catalog has it.
    #[serde(skip_serializing_if = "Option::is_none")]
    roaster_id: Option<Uuid>,
    beans: Vec<ImportBean>,
    /// False when the shop has more products than were read. A collection of the shop has fewer.
    is_complete: bool,
}

/// A product, with what could be read about it.
#[derive(Serialize, ToSchema)]
pub struct ImportBean {
    /// The id that the bean gets when it is saved.
    id: Uuid,
    name: String,
    #[serde(skip_serializing_if = "Option::is_none")]
    origin_country: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    process: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    variety: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    roast_level: Option<String>,
    #[serde(skip_serializing_if = "Vec::is_empty")]
    flavor_notes: Vec<String>,
    is_blend: bool,
    /// False when it looks like something else, such as a mug.
    is_coffee: bool,
    /// Whether the shop has a photo, which is saved with the bean.
    has_photo: bool,
    /// The bean of this roaster with the same name, when the catalog has it.
    #[serde(skip_serializing_if = "Option::is_none")]
    existing_id: Option<Uuid>,
}

impl From<&imports::Preview> for ImportPreview {
    fn from(preview: &imports::Preview) -> Self {
        Self {
            id: preview.id,
            roaster_name: preview.roaster_name.clone(),
            roaster_id: preview.roaster_id,
            beans: preview.beans.iter().map(Into::into).collect(),
            is_complete: preview.is_complete,
        }
    }
}

impl From<&imports::PreviewBean> for ImportBean {
    fn from(item: &imports::PreviewBean) -> Self {
        let bean = item.bean.clone();
        Self {
            id: item.id,
            name: bean.name,
            origin_country: bean.origin_country,
            process: bean.process,
            variety: bean.variety,
            roast_level: bean.roast_level,
            flavor_notes: bean.flavor_notes,
            is_blend: bean.is_blend,
            is_coffee: bean.is_coffee,
            has_photo: bean.photo.is_some(),
            existing_id: item.existing_id,
        }
    }
}

/// Reads the products of a shop and saves nothing. The preview replaces the caller's previous one.
#[utoipa::path(
    post,
    operation_id = "preview_import",
    path = "/api/v1/imports/shopify",
    request_body = ShopifyImport,
    responses(
        (status = 200, body = ImportPreview),
        (status = 401, body = ErrorBody),
        (status = 422, body = ErrorBody, description = "There is no Shopify shop at this address"),
        (status = 502, body = ErrorBody, description = "The shop refuses or does not answer"),
    ),
    security(("bearer" = []))
)]
pub async fn preview(
    State(state): State<AppState>,
    Session(user): Session,
    Json(request): Json<ShopifyImport>,
) -> Result<Json<ImportPreview>, Error> {
    let preview = imports::preview(
        &state.pool,
        &*state.web,
        &state.previews,
        &user,
        &request.url,
    )
    .await?;
    Ok(Json((&*preview).into()))
}

#[derive(Deserialize, ToSchema)]
pub struct ImportCommit {
    /// Replaces the name in the preview. An existing roaster with this name is used.
    roaster_name: Option<String>,
    /// The beans to save, at most 50.
    bean_ids: HashSet<Uuid>,
}

/// Saves the chosen beans of a preview with their photos, and the roaster when it is new. A bean that
/// was saved from this preview before stays as it is.
#[utoipa::path(
    post,
    operation_id = "commit_import",
    path = "/api/v1/imports/shopify/{id}/commit",
    params(("id" = Uuid, Path,)),
    request_body = ImportCommit,
    responses(
        (status = 200, body = Vec<Bean>, description = "The beans as saved"),
        (status = 401, body = ErrorBody),
        (status = 404, body = ErrorBody, description = "The preview is gone"),
        (status = 422, body = ErrorBody),
    ),
    security(("bearer" = []))
)]
pub async fn commit(
    State(state): State<AppState>,
    Session(user): Session,
    Path(id): Path<Uuid>,
    Json(request): Json<ImportCommit>,
) -> Result<Json<Vec<Bean>>, Error> {
    let selection = Selection {
        preview_id: id,
        roaster_name: request.roaster_name,
        bean_ids: request.bean_ids,
    };
    let beans = imports::commit(
        &state.pool,
        &*state.web,
        &state.images,
        &state.previews,
        &user,
        selection,
    )
    .await?;
    Ok(Json(beans.into_iter().map(Into::into).collect()))
}
