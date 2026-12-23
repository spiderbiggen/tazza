SELECT id,
       brand,
       name,
       aliases,
       category AS "category: MethodCategory",
       temp_control AS "temp_control: TempControl",
       notes
FROM brewer
WHERE deleted_at IS NULL
ORDER BY brand, name, id
