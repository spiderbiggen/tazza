-- Locks the row so its model cannot be compared with an outdated one.
SELECT id,
       brewer_id,
       nickname,
       notes,
       created_at AS "created_at: jiff_sqlx::Timestamp",
       updated_at AS "updated_at: jiff_sqlx::Timestamp"
FROM user_brewer
WHERE id = $1
  AND owner_id = $2
  AND deleted_at IS NULL
FOR UPDATE
