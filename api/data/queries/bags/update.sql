UPDATE bag
SET roasted_on   = $3,
    purchased_on = $4,
    weight_g     = $5,
    price_cents  = $6,
    opened_on    = $7,
    finished_on  = $8,
    notes        = $9,
    updated_at   = NOW()
WHERE id = $1
  AND owner_id = $2
  AND deleted_at IS NULL
