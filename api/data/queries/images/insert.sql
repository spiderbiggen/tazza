-- Inserts nothing when a photo with the same file is there.
INSERT INTO image (id, sha256, width, height, created_by)
VALUES ($1, $2, $3, $4, $5)
ON CONFLICT (sha256) WHERE deleted_at IS NULL DO NOTHING
