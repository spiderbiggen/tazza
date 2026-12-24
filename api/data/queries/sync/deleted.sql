SELECT 'bag' AS "kind!", id AS "id!"
FROM bag
WHERE owner_id = $1
  AND deleted_at IS NOT NULL
  AND changed_at > $2
UNION ALL
SELECT 'brew', id
FROM brew
WHERE owner_id = $1
  AND deleted_at IS NOT NULL
  AND changed_at > $2
UNION ALL
SELECT 'recipe', id
FROM recipe
WHERE owner_id = $1
  AND deleted_at IS NOT NULL
  AND changed_at > $2
UNION ALL
SELECT 'method', id
FROM method
WHERE owner_id = $1
  AND deleted_at IS NOT NULL
  AND changed_at > $2
UNION ALL
SELECT 'user_grinder', id
FROM user_grinder
WHERE owner_id = $1
  AND deleted_at IS NOT NULL
  AND changed_at > $2
UNION ALL
SELECT 'user_brewer', id
FROM user_brewer
WHERE owner_id = $1
  AND deleted_at IS NOT NULL
  AND changed_at > $2
