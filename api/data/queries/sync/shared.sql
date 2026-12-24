-- The shared rows that the user's rows refer to, when either changed after $2 (NULL means ever), and
-- the public recipes that are built in or that the user brewed with.
WITH used AS (SELECT kind, id, MAX(changed_at) AS changed_at
              FROM catalog_use
              WHERE user_id = $1
              GROUP BY kind, id),
     used_bean AS (SELECT b.id, b.roaster_id, GREATEST(b.changed_at, used.changed_at) AS changed_at
                   FROM bean b
                            JOIN used ON used.kind = 'bean' AND used.id = b.id)
SELECT 'bean' AS "kind!", id AS "id!"
FROM used_bean
WHERE $2::timestamptz IS NULL
   OR changed_at > $2
UNION
SELECT 'roaster', r.id
FROM roaster r
         JOIN used_bean b ON b.roaster_id = r.id
WHERE $2::timestamptz IS NULL
   OR GREATEST(r.changed_at, b.changed_at) > $2
UNION
SELECT 'grinder', g.id
FROM grinder g
         JOIN used ON used.kind = 'grinder' AND used.id = g.id
WHERE $2::timestamptz IS NULL
   OR GREATEST(g.changed_at, used.changed_at) > $2
UNION
SELECT 'brewer', b.id
FROM brewer b
         JOIN used ON used.kind = 'brewer' AND used.id = b.id
WHERE $2::timestamptz IS NULL
   OR GREATEST(b.changed_at, used.changed_at) > $2
UNION
SELECT 'recipe', r.id
FROM recipe r
         LEFT JOIN brew b ON b.recipe_id = r.id AND b.owner_id = $1 AND b.deleted_at IS NULL
WHERE r.is_public
  AND r.deleted_at IS NULL
  AND r.owner_id IS DISTINCT FROM $1
  AND (r.owner_id IS NULL OR b.id IS NOT NULL)
  AND ($2::timestamptz IS NULL OR GREATEST(r.changed_at, b.changed_at) > $2)
