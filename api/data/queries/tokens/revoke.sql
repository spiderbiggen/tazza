UPDATE api_token
SET deleted_at = NOW(),
    updated_at = NOW()
WHERE id = $1
  AND owner_id = $2
  AND deleted_at IS NULL
RETURNING id
