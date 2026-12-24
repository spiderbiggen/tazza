INSERT INTO brewer (id, brand, name, aliases, category, temp_control, notes, created_by)
VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
ON CONFLICT (id) DO NOTHING
