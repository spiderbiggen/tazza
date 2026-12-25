INSERT INTO api_token (id, owner_id, name, token_hash, expires_at)
VALUES ($1, $2, $3, $4, NOW() + MAKE_INTERVAL(secs => $5))
