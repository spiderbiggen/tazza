-- Whether a bag or brew of anyone but $2 refers to the bean.
SELECT EXISTS (SELECT 1 FROM bag WHERE bean_id = $1 AND owner_id <> $2 AND deleted_at IS NULL)
           OR EXISTS (SELECT 1 FROM brew WHERE bean_id = $1 AND owner_id <> $2 AND deleted_at IS NULL) AS "used!"
