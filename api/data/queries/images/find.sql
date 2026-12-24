SELECT id, width, height, created_by, created_at AS "created_at: jiff_sqlx::Timestamp"
FROM image
WHERE sha256 = $1
  AND deleted_at IS NULL
