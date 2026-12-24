-- The built-in methods when $1 is NULL, or else the methods of that owner.
SELECT id, name, category AS "category: MethodCategory"
FROM method
WHERE owner_id IS NOT DISTINCT FROM $1
  AND deleted_at IS NULL
  AND ($2::timestamptz IS NULL OR changed_at > $2)
ORDER BY name, id
