SELECT id,
       brand,
       name,
       aliases,
       burr_tag,
       setting_type AS "setting_type: SettingType",
       finer_is AS "finer_is: FinerIs",
       min_main,
       max_main,
       step_main,
       min_fine,
       max_fine,
       step_fine,
       created_by
FROM grinder
WHERE deleted_at IS NULL
  AND ($1::timestamptz IS NULL OR changed_at > $1)
  AND ($2::uuid[] IS NULL OR id = ANY ($2))
ORDER BY brand, name, id
