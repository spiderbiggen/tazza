UPDATE roaster
SET name          = $2,
    country       = $3,
    website       = $4,
    logo_image_id = $5,
    updated_at    = NOW()
WHERE id = $1
  AND deleted_at IS NULL
