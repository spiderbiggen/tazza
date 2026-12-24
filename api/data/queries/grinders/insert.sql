INSERT INTO grinder (id, brand, name, aliases, burr_tag, setting_type, finer_is, min_main, max_main, step_main, min_fine, max_fine, step_fine, created_by)
VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14)
ON CONFLICT (id) DO NOTHING
