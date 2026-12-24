UPDATE grinder
SET brand        = $2,
    name         = $3,
    aliases      = $4,
    burr_tag     = $5,
    setting_type = $6,
    finer_is     = $7,
    min_main     = $8,
    max_main     = $9,
    step_main    = $10,
    min_fine     = $11,
    max_fine     = $12,
    step_fine    = $13,
    updated_at   = NOW()
WHERE id = $1
  AND deleted_at IS NULL
