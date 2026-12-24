UPDATE user_brewer
SET nickname   = $3,
    notes      = $4,
    updated_at = NOW()
WHERE id = $1
  AND owner_id = $2
  AND deleted_at IS NULL
