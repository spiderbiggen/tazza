-- Whether anything refers to the row, or anything of someone else than $3 when that is given.
SELECT EXISTS (SELECT 1
               FROM catalog_use
               WHERE kind = $1
                 AND id = $2
                 AND ($3::uuid IS NULL OR user_id IS DISTINCT FROM $3)) AS "used!"
