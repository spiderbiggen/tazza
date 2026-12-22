UPDATE user_grinder
SET nickname      = $3,
    calibrated_at = $4,
    notes         = $5,
    updated_at    = NOW()
WHERE id = $1
  AND owner_id = $2
  AND deleted_at IS NULL
