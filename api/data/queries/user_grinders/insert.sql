INSERT INTO user_grinder (id, owner_id, grinder_id, nickname, calibrated_at, notes)
VALUES ($1, $2, $3, $4, $5, $6)
ON CONFLICT (id) DO NOTHING
