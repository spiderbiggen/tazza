SELECT id, name, category AS "category: MethodCategory"
FROM method
WHERE deleted_at IS NULL
ORDER BY name, id
