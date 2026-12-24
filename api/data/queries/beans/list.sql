-- A NULL parameter means "no filter". $5 matches beans that have any of the tags, and
-- $7 those that have each of the words somewhere.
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
WHERE deleted_at IS NULL
  AND ($1::text IS NULL OR barcode = $1)
  AND ($2::text IS NULL OR roast_level = $2)
  AND ($3::text IS NULL OR origin_country = $3)
  AND ($4::text IS NULL OR process = $4)
  AND ($5::text[] IS NULL OR EXISTS (SELECT 1
                                     FROM bean_flavor_tag t
                                     WHERE t.bean_id = bean.id
                                       AND t.tag_id = ANY ($5)))
  AND ($6::uuid IS NULL OR roaster_id = $6)
  AND ($7::text[] IS NULL OR NOT EXISTS (SELECT 1
                                         FROM UNNEST($7::text[]) AS word
                                         WHERE STRPOS(LOWER(CONCAT_WS(' ', name,
                                                                      (SELECT r.name FROM roaster r WHERE r.id = roaster_id),
                                                                      origin_country, process, variety,
                                                                      ARRAY_TO_STRING(flavor_notes, ' '))),
                                                      LOWER(word)) = 0))
  AND ($8::timestamptz IS NULL OR changed_at > $8)
  AND ($9::uuid[] IS NULL OR id = ANY ($9))
ORDER BY name, id
