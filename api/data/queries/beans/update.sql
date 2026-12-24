UPDATE bean
SET roaster_id     = $2,
    name           = $3,
    origin_country = $4,
    process        = $5,
    variety        = $6,
    roast_level    = $7,
    flavor_notes   = $8,
    is_blend       = $9,
    barcode        = $10,
    image_id       = $11,
    updated_at     = NOW()
WHERE id = $1
  AND deleted_at IS NULL
