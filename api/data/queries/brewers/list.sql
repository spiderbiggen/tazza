SELECT id,
       brand,
       name,
       aliases,
       category AS "category: MethodCategory",
       temp_control AS "temp_control: TempControl",
       notes,
       created_by
FROM brewer
WHERE deleted_at IS NULL
  AND ($1::timestamptz IS NULL OR changed_at > $1)
  AND ($2::uuid[] IS NULL OR id = ANY ($2))
ORDER BY brand, name, id
