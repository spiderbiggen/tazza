SELECT id, name, country, website, logo_image_id, created_by, created_at AS "created_at: jiff_sqlx::Timestamp", updated_at AS "updated_at: jiff_sqlx::Timestamp"
FROM roaster
WHERE deleted_at IS NULL
  AND ($1::timestamptz IS NULL OR changed_at > $1)
  AND ($2::uuid[] IS NULL OR id = ANY ($2))
ORDER BY name, id
