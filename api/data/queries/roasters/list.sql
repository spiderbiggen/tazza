SELECT id, name, country, website, logo_image_id, created_by, created_at AS "created_at: jiff_sqlx::Timestamp", updated_at AS "updated_at: jiff_sqlx::Timestamp"
FROM roaster
WHERE deleted_at IS NULL
ORDER BY name, id
