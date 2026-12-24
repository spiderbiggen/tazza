-- Locks the row so a concurrent edit cannot slip past the permission check.
SELECT created_by AS "created_by?"
FROM grinder
WHERE id = $1
  AND deleted_at IS NULL
FOR UPDATE
