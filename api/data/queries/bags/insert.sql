INSERT INTO bag (id, owner_id, bean_id, roasted_on, purchased_on, weight_g, price_cents, opened_on, finished_on, notes)
VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10)
ON CONFLICT (id) DO NOTHING
