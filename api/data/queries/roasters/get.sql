SELECT id, name, country, website, logo_image_id, created_by, created_at AS "created_at: jiff_sqlx::Timestamp", updated_at AS "updated_at: jiff_sqlx::Timestamp"
FROM roaster
WHERE id = $1
  AND deleted_at IS NULL
