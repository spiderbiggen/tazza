-- Whether anyone may see the photo: a bean or roaster refers to it.
SELECT EXISTS (SELECT 1 FROM bean b WHERE b.image_id = image.id AND b.deleted_at IS NULL)
           OR EXISTS (SELECT 1 FROM roaster r WHERE r.logo_image_id = image.id AND r.deleted_at IS NULL) AS "is_public!"
FROM image
WHERE id = $1
  AND deleted_at IS NULL
