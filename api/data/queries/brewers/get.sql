SELECT id,
       brand,
       name,
       aliases,
       category AS "category: MethodCategory",
       temp_control AS "temp_control: TempControl",
       notes,
       created_by
FROM brewer
WHERE id = $1
  AND deleted_at IS NULL
