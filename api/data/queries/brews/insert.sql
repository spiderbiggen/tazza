INSERT INTO brew (id, owner_id, brewed_at, bean_id, user_grinder_id, method_id, grind_main, grind_fine,
                  dose_g, yield_g, water_g, water_temp_c, time_s, rating, score, taste_tags, notes)
VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16, $17)
ON CONFLICT (id) DO NOTHING
