-- Photos. The files are in the folder of images, two sizes for each row.
CREATE TABLE image
(
    id         uuid PRIMARY KEY,
    -- Of the uploaded file, which itself is not kept.
    sha256     bytea       NOT NULL CHECK (LENGTH(sha256) = 32),
    -- Of the largest size.
    width      integer     NOT NULL CHECK (width > 0),
    height     integer     NOT NULL CHECK (height > 0),
    created_by uuid        NOT NULL REFERENCES app_user (id),
    created_at timestamptz NOT NULL DEFAULT NOW(),
    updated_at timestamptz NOT NULL DEFAULT NOW(),
    deleted_at timestamptz
);

CREATE UNIQUE INDEX image_sha256_key ON image (sha256) WHERE deleted_at IS NULL;

ALTER TABLE bean
    ADD COLUMN image_id uuid REFERENCES image (id);
ALTER TABLE roaster
    ADD COLUMN logo_image_id uuid REFERENCES image (id);

CREATE INDEX bean_image_id_idx ON bean (image_id) WHERE image_id IS NOT NULL;
CREATE INDEX roaster_logo_image_id_idx ON roaster (logo_image_id) WHERE logo_image_id IS NOT NULL;

CREATE TRIGGER bean_image_id_live
    AFTER INSERT OR UPDATE OF image_id
    ON bean
    FOR EACH ROW
EXECUTE FUNCTION require_live('image_id', 'image');

CREATE TRIGGER roaster_logo_image_id_live
    AFTER INSERT OR UPDATE OF logo_image_id
    ON roaster
    FOR EACH ROW
EXECUTE FUNCTION require_live('logo_image_id', 'image');

-- As before, and the photos of beans and roasters.
CREATE OR REPLACE VIEW catalog_use (kind, id, user_id) AS
SELECT 'roaster', roaster_id, created_by
FROM bean
WHERE roaster_id IS NOT NULL
  AND deleted_at IS NULL
UNION ALL
SELECT 'bean', bean_id, owner_id
FROM bag
WHERE deleted_at IS NULL
UNION ALL
SELECT 'bean', bean_id, owner_id
FROM brew
WHERE deleted_at IS NULL
UNION ALL
SELECT 'bean', bean_id, owner_id
FROM recipe
WHERE bean_id IS NOT NULL
  AND deleted_at IS NULL
UNION ALL
SELECT 'bean', o.bean_id, u.owner_id
FROM grind_offset o
         JOIN user_grinder u ON u.id = o.user_grinder_id
WHERE u.deleted_at IS NULL
UNION ALL
SELECT 'grinder', grinder_id, owner_id
FROM user_grinder
WHERE deleted_at IS NULL
UNION ALL
SELECT 'grinder', g.grinder_id, r.owner_id
FROM grind_range g
         JOIN recipe r ON r.id = g.recipe_id
WHERE r.deleted_at IS NULL
UNION ALL
SELECT 'brewer', brewer_id, owner_id
FROM user_brewer
WHERE deleted_at IS NULL
UNION ALL
SELECT 'brewer', brewer_id, owner_id
FROM recipe
WHERE brewer_id IS NOT NULL
  AND deleted_at IS NULL
UNION ALL
SELECT 'image', image_id, created_by
FROM bean
WHERE image_id IS NOT NULL
  AND deleted_at IS NULL
UNION ALL
SELECT 'image', logo_image_id, created_by
FROM roaster
WHERE logo_image_id IS NOT NULL
  AND deleted_at IS NULL;
