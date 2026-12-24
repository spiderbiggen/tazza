UPDATE brewer
SET brand        = $2,
    name         = $3,
    aliases      = $4,
    category     = $5,
    temp_control = $6,
    notes        = $7,
    updated_at   = NOW()
WHERE id = $1
  AND deleted_at IS NULL
