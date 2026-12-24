use crate::AppState;
use crate::application::catalog::{self, CatalogKind};
use crate::error::{Error, ErrorBody};
use crate::http::session::{EditedAt, Editor};
use crate::http::{CatalogDeleteResponses, Deleted, put_response};
use axum::Json;
use axum::extract::{Path, Query, State};
use axum::http::StatusCode;
use data::models;
use jiff::Timestamp;
use serde::{Deserialize, Serialize};
use utoipa::{IntoParams, ToSchema};
use uuid::Uuid;

#[derive(Serialize, ToSchema)]
pub struct Bean {
    id: Uuid,
    #[serde(skip_serializing_if = "Option::is_none")]
    roaster_id: Option<Uuid>,
    name: String,
    #[serde(skip_serializing_if = "Option::is_none")]
    origin_country: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    process: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    variety: Option<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    roast_level: Option<String>,
    /// Free-text tasting notes.
    #[serde(skip_serializing_if = "Vec::is_empty")]
    flavor_notes: Vec<String>,
    /// Slugs from `GET /api/v1/flavor-tags`.
    #[serde(skip_serializing_if = "Vec::is_empty")]
    flavor_tags: Vec<String>,
    is_blend: bool,
    #[serde(skip_serializing_if = "Option::is_none")]
    barcode: Option<String>,
    /// The photo, see `GET /api/v1/images/{id}`.
    #[serde(skip_serializing_if = "Option::is_none")]
    image_id: Option<Uuid>,
    created_by: Uuid,
    #[schema(value_type = String, format = DateTime)]
    created_at: Timestamp,
    #[schema(value_type = String, format = DateTime)]
    updated_at: Timestamp,
}

impl From<models::Bean> for Bean {
    fn from(bean: models::Bean) -> Self {
        Self {
            id: bean.id,
            roaster_id: bean.roaster_id,
            name: bean.name,
            origin_country: bean.origin_country,
            process: bean.process,
            variety: bean.variety,
            roast_level: bean.roast_level,
            flavor_notes: bean.flavor_notes,
            flavor_tags: bean.flavor_tags,
            is_blend: bean.is_blend,
            barcode: bean.barcode,
            image_id: bean.image_id,
            created_by: bean.created_by,
            created_at: bean.created_at.to_jiff(),
            updated_at: bean.updated_at.to_jiff(),
        }
    }
}

/// The editable fields of a bean.
#[derive(Deserialize, ToSchema)]
pub struct BeanFields {
    roaster_id: Option<Uuid>,
    name: String,
    origin_country: Option<String>,
    process: Option<String>,
    variety: Option<String>,
    roast_level: Option<String>,
    #[serde(default)]
    flavor_notes: Vec<String>,
    /// Slugs from `GET /api/v1/flavor-tags`; unknown slugs are rejected.
    #[serde(default)]
    flavor_tags: Vec<String>,
    #[serde(default)]
    is_blend: bool,
    /// Not unique: several products may share a barcode.
    barcode: Option<String>,
    /// A photo from `POST /api/v1/images`.
    image_id: Option<Uuid>,
}

impl BeanFields {
    /// Splits the request into the stored fields and the flavour tag slugs.
    fn into_parts(self) -> (models::BeanFields, Vec<String>) {
        let fields = models::BeanFields {
            roaster_id: self.roaster_id,
            name: self.name,
            origin_country: self.origin_country,
            process: self.process,
            variety: self.variety,
            roast_level: self.roast_level,
            flavor_notes: self.flavor_notes,
            is_blend: self.is_blend,
            barcode: self.barcode,
            image_id: self.image_id,
        };
        (fields, self.flavor_tags)
    }
}

#[derive(Deserialize, IntoParams)]
pub struct BeanQuery {
    /// Only beans that have each of these words in their name, roaster, origin, process, variety or
    /// flavour notes, ignoring case.
    q: Option<String>,
    /// Only beans of this roaster.
    roaster_id: Option<Uuid>,
    /// Only beans with this barcode (may match several or none).
    barcode: Option<String>,
    /// Only beans with this roast level.
    roast_level: Option<String>,
    /// Only beans from this origin country.
    origin_country: Option<String>,
    /// Only beans with this process.
    process: Option<String>,
    /// Comma-separated flavour tag slugs; a bean matches if it has any of them.
    flavor_tags: Option<String>,
    /// Only beans that were stored after this moment. It does not tell which were deleted.
    #[param(value_type = Option<String>, format = DateTime)]
    updated_since: Option<Timestamp>,
}

/// The slugs in a comma-separated list, or `None` when there are none, which means no filter.
fn parse_tags(list: Option<&str>) -> Option<Vec<String>> {
    let tags: Vec<String> = list?
        .split(',')
        .map(str::trim)
        .filter(|tag| !tag.is_empty())
        .map(str::to_owned)
        .collect();
    (!tags.is_empty()).then_some(tags)
}

/// The words in a search, or `None` when there are none, which means no filter.
pub(super) fn parse_words(text: Option<&str>) -> Option<Vec<String>> {
    let words: Vec<String> = text?.split_whitespace().map(str::to_owned).collect();
    (!words.is_empty()).then_some(words)
}

impl From<BeanQuery> for models::BeanFilter {
    fn from(query: BeanQuery) -> Self {
        Self {
            barcode: query.barcode,
            roast_level: query.roast_level,
            origin_country: query.origin_country,
            process: query.process,
            flavor_tags: parse_tags(query.flavor_tags.as_deref()),
            roaster_id: query.roaster_id,
            words: parse_words(query.q.as_deref()),
            rows: models::RowFilter {
                changed_since: query.updated_since.map(Into::into),
                ids: None,
            },
        }
    }
}

/// List beans, optionally only those that match a search and filters.
#[utoipa::path(get, path = "/api/v1/beans", operation_id = "list_beans", tag = "catalog", params(BeanQuery), responses((status = 200, body = Vec<Bean>)))]
pub async fn list(
    State(AppState { pool, .. }): State<AppState>,
    Query(query): Query<BeanQuery>,
) -> Result<Json<Vec<Bean>>, Error> {
    let beans = catalog::list_beans(&pool, &query.into()).await?;
    Ok(Json(beans.into_iter().map(Into::into).collect()))
}

/// Get one bean.
#[utoipa::path(
    get,
    path = "/api/v1/beans/{id}", operation_id = "get_bean", tag = "catalog",
    params(("id" = Uuid, Path)),
    responses((status = 200, body = Bean), (status = 404, body = ErrorBody))
)]
pub async fn get(
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Json<Bean>, Error> {
    Ok(Json(catalog::get_bean(&pool, id).await?.into()))
}

/// Add a bean to the shared catalog, or replace the one with this id.
///
/// The body is the whole bean: an optional field that is left out is cleared. Replacing is allowed
/// for admins, and for its creator until someone else uses it. The id of a deleted bean responds 404.
#[utoipa::path(
    put,
    path = "/api/v1/beans/{id}", operation_id = "put_bean", tag = "catalog",
    params(("id" = Uuid, Path, description = "Client-generated `UUIDv7`."), EditedAt),
    request_body = BeanFields,
    security(("bearer" = [])),
    responses(
        (status = 200, description = "Replaced", body = Bean),
        (status = 201, description = "Created", body = Bean),
        (status = 401, body = ErrorBody),
        (status = 403, body = ErrorBody),
        (status = 404, body = ErrorBody),
        (status = 409, description = "A later edit is stored", body = ErrorBody),
        (status = 422, body = ErrorBody),
    )
)]
pub async fn put(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
    Json(request): Json<BeanFields>,
) -> Result<(StatusCode, Json<Bean>), Error> {
    let (fields, tags) = request.into_parts();
    let bean = catalog::put_bean(&pool, &edit, id, fields, &tags).await?;
    Ok(put_response(bean))
}

/// Delete a bean from the shared catalog.
///
/// The rules for replacing it apply, and no bag, brew, recipe or grind offset may refer to it anymore.
#[utoipa::path(
    delete,
    path = "/api/v1/beans/{id}", operation_id = "delete_bean", tag = "catalog",
    params(("id" = Uuid, Path), EditedAt),
    security(("bearer" = [])),
    responses(CatalogDeleteResponses)
)]
pub async fn delete(
    Editor(edit): Editor,
    State(AppState { pool, .. }): State<AppState>,
    Path(id): Path<Uuid>,
) -> Result<Deleted, Error> {
    catalog::delete(&pool, &edit, CatalogKind::Bean, id).await?;
    Ok(Deleted)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn tag_lists_are_split_and_trimmed() {
        assert_eq!(
            parse_tags(Some("fruity, roasted")),
            Some(vec!["fruity".to_owned(), "roasted".to_owned()])
        );
    }

    #[test]
    fn a_search_is_split_into_words() {
        assert_eq!(
            parse_words(Some(" kiln  washed ")),
            Some(vec!["kiln".to_owned(), "washed".to_owned()])
        );
        assert_eq!(parse_words(Some("  ")), None);
        assert_eq!(parse_words(None), None);
    }

    #[test]
    fn an_empty_tag_list_means_no_filter() {
        assert_eq!(parse_tags(None), None);
        assert_eq!(parse_tags(Some("")), None);
        assert_eq!(parse_tags(Some(" , ")), None);
    }
}
