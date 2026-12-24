-- Leaves the row alone and returns nothing if it is deleted or belongs to someone else.
INSERT INTO brew (id, owner_id, brewed_at, bean_id, user_grinder_id, method_id, grind_main, grind_fine,
                  dose_g, yield_g, water_g, water_temp_c, time_s, rating, score, taste_tags, notes, bag_id,
                  user_brewer_id, recipe_id)
VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16, $17, $18, $19, $20)
ON CONFLICT (id) DO UPDATE
    SET brewed_at       = excluded.brewed_at,
        bean_id         = excluded.bean_id,
        user_grinder_id = excluded.user_grinder_id,
        method_id       = excluded.method_id,
        grind_main      = excluded.grind_main,
        grind_fine      = excluded.grind_fine,
        dose_g          = excluded.dose_g,
        yield_g         = excluded.yield_g,
        water_g         = excluded.water_g,
        water_temp_c    = excluded.water_temp_c,
        time_s          = excluded.time_s,
        rating          = excluded.rating,
        score           = excluded.score,
        taste_tags      = excluded.taste_tags,
        notes           = excluded.notes,
        bag_id          = excluded.bag_id,
        user_brewer_id  = excluded.user_brewer_id,
        recipe_id       = excluded.recipe_id,
        updated_at      = NOW()
    WHERE brew.owner_id = excluded.owner_id
      AND brew.deleted_at IS NULL
RETURNING old.id IS NULL AS "created!"
