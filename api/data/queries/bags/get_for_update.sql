-- Locks the row so its bean cannot be compared with an outdated one.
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
WHERE id = $1
  AND owner_id = $2
  AND deleted_at IS NULL
FOR UPDATE
