SELECT id, name, country, website, created_by, created_at, updated_at
FROM roaster
WHERE deleted_at IS NULL
ORDER BY name, id
