-- Leaves the row alone and returns nothing if it is deleted, built in or belongs to someone else.
INSERT INTO recipe (id, owner_id, method_id, bean_id, brewer_id, name, dose_g, target_g, water_temp_c,
                    temp_note, time_s, rest_from_day, rest_to_day, steps, notes, is_public)
VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16)
ON CONFLICT (id) DO UPDATE
    SET method_id     = excluded.method_id,
        bean_id       = excluded.bean_id,
        brewer_id     = excluded.brewer_id,
        name          = excluded.name,
        dose_g        = excluded.dose_g,
        target_g      = excluded.target_g,
        water_temp_c  = excluded.water_temp_c,
        temp_note     = excluded.temp_note,
        time_s        = excluded.time_s,
        rest_from_day = excluded.rest_from_day,
        rest_to_day   = excluded.rest_to_day,
        steps         = excluded.steps,
        notes         = excluded.notes,
        is_public     = excluded.is_public,
        updated_at    = NOW()
    WHERE recipe.owner_id = excluded.owner_id
      AND recipe.deleted_at IS NULL
RETURNING old.id IS NULL AS "created!"
