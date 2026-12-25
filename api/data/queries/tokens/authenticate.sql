-- Resolves a token hash to its owner and records the use, unless that was done within a minute.
WITH used AS (
    UPDATE api_token
        SET last_used_at = NOW()
        WHERE token_hash = $1
            AND deleted_at IS NULL
            AND (last_used_at IS NULL OR last_used_at < NOW() - INTERVAL '1 minute'))
SELECT u.id AS "id!", (u.role = 'admin') AS "is_admin!"
FROM api_token t
         JOIN app_user u ON u.id = t.owner_id AND u.deleted_at IS NULL
WHERE t.token_hash = $1
  AND t.deleted_at IS NULL
  AND (t.expires_at IS NULL OR t.expires_at > NOW())
