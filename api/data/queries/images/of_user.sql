-- The photos that the user uploaded, and those of the beans that their rows refer to and of the
-- roasters of those beans.
WITH used_bean AS (SELECT b.image_id, b.roaster_id
                   FROM bean b
                   WHERE b.id IN (SELECT id FROM catalog_use WHERE user_id = $1 AND kind = 'bean'))
SELECT id
FROM image
WHERE deleted_at IS NULL
  AND (created_by = $1
    OR id IN (SELECT image_id FROM used_bean)
    OR id IN (SELECT r.logo_image_id FROM roaster r WHERE r.id IN (SELECT roaster_id FROM used_bean)))
ORDER BY id
