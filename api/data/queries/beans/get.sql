SELECT id,
       roaster_id,
       name,
       origin_country,
       process,
       variety,
       roast_level,
       flavor_notes,
       ARRAY(SELECT tag_id FROM bean_flavor_tag t WHERE t.bean_id = bean.id ORDER BY tag_id) AS "flavor_tags!",
       is_blend,
       barcode,
       image_id,
       created_by,
       created_at AS "created_at: jiff_sqlx::Timestamp",
       updated_at AS "updated_at: jiff_sqlx::Timestamp"
FROM bean
WHERE id = $1
  AND deleted_at IS NULL
