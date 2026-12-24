INSERT INTO roaster (id, name, country, website, created_by, logo_image_id)
VALUES ($1, $2, $3, $4, $5, $6)
ON CONFLICT (id) DO NOTHING
