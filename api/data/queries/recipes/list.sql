-- Public recipes when $1 is NULL, or else the recipes of that owner. For $2 and $3, NULL means "no
-- filter".
SELECT id,
       owner_id IS NULL AS "is_builtin!",
       method_id,
       bean_id,
       brewer_id,
       name,
       dose_g,
       target_g,
       water_temp_c,
       temp_note,
       time_s,
       rest_from_day,
       rest_to_day,
       steps AS "steps: Json<Vec<RecipeStep>>",
       (SELECT COALESCE(JSONB_AGG(TO_JSONB(g) - 'recipe_id' ORDER BY g.grinder_id), '[]')
        FROM grind_range g
        WHERE g.recipe_id = recipe.id) AS "grind_ranges!: Json<Vec<GrindRange>>",
       notes,
       is_public,
       created_at AS "created_at: jiff_sqlx::Timestamp",
       updated_at AS "updated_at: jiff_sqlx::Timestamp"
FROM recipe
WHERE CASE WHEN $1::uuid IS NULL THEN is_public ELSE owner_id = $1 END
  AND ($2::uuid IS NULL OR id = $2)
  AND ($3::uuid IS NULL OR method_id = $3)
  AND deleted_at IS NULL
  AND ($4::timestamptz IS NULL OR changed_at > $4)
  AND ($5::uuid[] IS NULL OR id = ANY ($5))
ORDER BY name, id
