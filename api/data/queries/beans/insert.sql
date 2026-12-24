INSERT INTO bean (id, roaster_id, name, origin_country, process, variety, roast_level, flavor_notes, is_blend, barcode,
                  created_by, image_id)
VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12)
ON CONFLICT (id) DO NOTHING
