-- A method of $2, or a built-in one when that is NULL.
SELECT id, name, category AS "category: MethodCategory"
FROM method
WHERE id = $1
  AND owner_id IS NOT DISTINCT FROM $2
  AND deleted_at IS NULL
