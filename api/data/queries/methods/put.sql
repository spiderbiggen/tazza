-- Leaves the row alone and returns nothing if it is deleted, built in or belongs to someone else.
INSERT INTO method (id, owner_id, name, category)
VALUES ($1, $2, $3, $4)
ON CONFLICT (id) DO UPDATE
    SET name       = excluded.name,
        category   = excluded.category,
        updated_at = NOW()
    WHERE method.owner_id = excluded.owner_id
      AND method.deleted_at IS NULL
RETURNING old.id IS NULL AS "created!"
