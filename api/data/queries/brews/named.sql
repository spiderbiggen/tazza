-- The owner's brews with names instead of ids, newest first. Gear, bags and recipes may be deleted.
SELECT brew.brewed_at AS "brewed_at: jiff_sqlx::Timestamp",
       method.name AS "method!",
       roaster.name AS "roaster?",
       bean.name AS "bean!",
       bag.roasted_on AS "roasted_on: jiff_sqlx::Date",
       COALESCE(user_grinder.nickname, CONCAT_WS(' ', grinder.brand, grinder.name)) AS "grinder!",
       brew.grind_main,
       brew.grind_fine,
       CASE
           WHEN user_brewer.id IS NOT NULL
               THEN COALESCE(user_brewer.nickname, CONCAT_WS(' ', brewer.brand, brewer.name)) END AS "brewer?",
       recipe.name AS "recipe?",
       brew.dose_g,
       brew.yield_g,
       brew.water_g,
       brew.water_temp_c,
       brew.time_s,
       brew.rating,
       brew.score,
       brew.taste_tags,
       brew.notes
FROM brew
         JOIN method ON method.id = brew.method_id
         JOIN bean ON bean.id = brew.bean_id
         LEFT JOIN roaster ON roaster.id = bean.roaster_id
         LEFT JOIN bag ON bag.id = brew.bag_id
         JOIN user_grinder ON user_grinder.id = brew.user_grinder_id
         JOIN grinder ON grinder.id = user_grinder.grinder_id
         LEFT JOIN user_brewer ON user_brewer.id = brew.user_brewer_id
         LEFT JOIN brewer ON brewer.id = user_brewer.brewer_id
         LEFT JOIN recipe ON recipe.id = brew.recipe_id
WHERE brew.owner_id = $1
  AND brew.deleted_at IS NULL
ORDER BY brew.brewed_at DESC, brew.id DESC
