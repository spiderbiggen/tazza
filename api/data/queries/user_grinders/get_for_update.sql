-- Locks the row so its model cannot be compared with an outdated one.
SELECT id,
       grinder_id,
       nickname,
       calibrated_at AS "calibrated_at: jiff_sqlx::Timestamp",
       notes,
       created_at AS "created_at: jiff_sqlx::Timestamp",
       updated_at AS "updated_at: jiff_sqlx::Timestamp"
FROM user_grinder
WHERE id = $1
  AND owner_id = $2
  AND deleted_at IS NULL
FOR UPDATE
