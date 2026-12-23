SELECT EXISTS (SELECT
               FROM recipe
               WHERE id = $1
                 AND (is_public OR owner_id = $2)
                 AND deleted_at IS NULL) AS "is_readable!"
