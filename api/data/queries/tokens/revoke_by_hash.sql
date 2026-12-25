UPDATE api_token
SET deleted_at = NOW(),
    updated_at = NOW()
WHERE token_hash = $1
  AND deleted_at IS NULL
