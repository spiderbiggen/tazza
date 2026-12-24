-- The model of one of the owner's grinders, or of a deleted one too when $3.
SELECT g.id,
       g.brand,
       g.name,
       g.aliases,
       g.burr_tag,
       g.setting_type AS "setting_type: SettingType",
       g.finer_is AS "finer_is: FinerIs",
       g.min_main,
       g.max_main,
       g.step_main,
       g.min_fine,
       g.max_fine,
       g.step_fine,
       g.created_by
FROM user_grinder u
         JOIN grinder g ON g.id = u.grinder_id
WHERE u.id = $1
  AND u.owner_id = $2
  AND (u.deleted_at IS NULL OR $3)
