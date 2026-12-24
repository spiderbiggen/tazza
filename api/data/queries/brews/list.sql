-- A NULL parameter means "no filter". The date range includes $5 and excludes $6.
SELECT id,
       brewed_at AS "brewed_at: jiff_sqlx::Timestamp",
       bean_id,
       bag_id,
       user_grinder_id,
       user_brewer_id,
       method_id,
       grind_main,
       grind_fine,
       dose_g,
       yield_g,
       water_g,
       water_temp_c,
       time_s,
       rating AS "rating: Rating",
       score,
       taste_tags,
       notes,
       recipe_id,
       created_at AS "created_at: jiff_sqlx::Timestamp",
       updated_at AS "updated_at: jiff_sqlx::Timestamp"
FROM brew
WHERE owner_id = $1
  AND deleted_at IS NULL
  AND ($2::uuid IS NULL OR bean_id = $2)
  AND ($3::uuid IS NULL OR user_grinder_id = $3)
  AND ($4::uuid IS NULL OR method_id = $4)
  AND ($5::timestamptz IS NULL OR brewed_at >= $5)
  AND ($6::timestamptz IS NULL OR brewed_at < $6)
  AND ($7::timestamptz IS NULL OR changed_at > $7)
ORDER BY brewed_at DESC, id DESC
