-- Resolves a token hash to its owner and records the use.
WITH used AS (
    UPDATE api_token
        SET last_used_at = NOW()
        WHERE token_hash = $1
            AND deleted_at IS NULL
        RETURNING owner_id)
SELECT u.id AS "id!", (u.role = 'admin') AS "is_admin!"
FROM used
         JOIN app_user u ON u.id = used.owner_id AND u.deleted_at IS NULL
