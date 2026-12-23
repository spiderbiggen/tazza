INSERT INTO user_brewer (id, owner_id, brewer_id, nickname, notes)
VALUES ($1, $2, $3, $4, $5)
ON CONFLICT (id) DO NOTHING
