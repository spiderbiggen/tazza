SELECT id,
       brewer_id,
       nickname,
       notes,
       created_at AS "created_at: jiff_sqlx::Timestamp",
       updated_at AS "updated_at: jiff_sqlx::Timestamp"
FROM user_brewer
WHERE owner_id = $1
  AND deleted_at IS NULL
  AND ($2::timestamptz IS NULL OR changed_at > $2)
ORDER BY created_at, id
