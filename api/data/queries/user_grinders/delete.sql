UPDATE user_grinder
SET deleted_at = NOW(),
    updated_at = NOW()
WHERE id = $1
  AND owner_id = $2
  AND deleted_at IS NULL
