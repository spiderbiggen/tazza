SELECT id, name, country, website, created_by, created_at, updated_at
FROM roaster
WHERE id = $1
  AND deleted_at IS NULL
