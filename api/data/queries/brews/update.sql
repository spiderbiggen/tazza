UPDATE brew
SET brewed_at       = $3,
    bean_id         = $4,
    user_grinder_id = $5,
    method_id       = $6,
    grind_main      = $7,
    grind_fine      = $8,
    dose_g          = $9,
    yield_g         = $10,
    water_g         = $11,
    water_temp_c    = $12,
    time_s          = $13,
    rating          = $14,
    score           = $15,
    taste_tags      = $16,
    notes           = $17,
    updated_at      = NOW()
WHERE id = $1
  AND owner_id = $2
  AND deleted_at IS NULL
