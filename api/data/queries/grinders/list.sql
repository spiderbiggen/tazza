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
ORDER BY brand, name, id
