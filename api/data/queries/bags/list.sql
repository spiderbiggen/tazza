-- A NULL $2 means every bean.
SELECT id,
       bean_id,
       roasted_on AS "roasted_on: jiff_sqlx::Date",
       purchased_on AS "purchased_on: jiff_sqlx::Date",
       weight_g,
       price_cents,
       opened_on AS "opened_on: jiff_sqlx::Date",
       finished_on AS "finished_on: jiff_sqlx::Date",
       notes,
       created_at AS "created_at: jiff_sqlx::Timestamp",
       updated_at AS "updated_at: jiff_sqlx::Timestamp"
FROM bag
WHERE owner_id = $1
  AND deleted_at IS NULL
  AND ($2::uuid IS NULL OR bean_id = $2)
  AND ($3::timestamptz IS NULL OR changed_at > $3)
ORDER BY roasted_on DESC NULLS LAST, created_at DESC, id DESC
