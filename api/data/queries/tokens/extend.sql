UPDATE api_token
SET expires_at = NOW() + MAKE_INTERVAL(secs => $2),
    updated_at = NOW()
WHERE token_hash = $1
  AND deleted_at IS NULL
  AND expires_at > NOW()
