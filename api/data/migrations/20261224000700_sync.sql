-- updated_at is when the user made the edit and decides which edit wins. changed_at is when the
-- server stored it and decides what a device has not seen yet: an edit can arrive long after it was
-- made. A new table with rows to sync needs this column, the trigger below and an index.
ALTER TABLE roaster
    ADD COLUMN changed_at timestamptz NOT NULL DEFAULT NOW();
ALTER TABLE bean
    ADD COLUMN changed_at timestamptz NOT NULL DEFAULT NOW();
ALTER TABLE method
    ADD COLUMN changed_at timestamptz NOT NULL DEFAULT NOW();
ALTER TABLE grinder
    ADD COLUMN changed_at timestamptz NOT NULL DEFAULT NOW();
ALTER TABLE brewer
    ADD COLUMN changed_at timestamptz NOT NULL DEFAULT NOW();
ALTER TABLE image
    ADD COLUMN changed_at timestamptz NOT NULL DEFAULT NOW();
ALTER TABLE user_grinder
    ADD COLUMN changed_at timestamptz NOT NULL DEFAULT NOW();
ALTER TABLE user_brewer
    ADD COLUMN changed_at timestamptz NOT NULL DEFAULT NOW();
ALTER TABLE bag
    ADD COLUMN changed_at timestamptz NOT NULL DEFAULT NOW();
ALTER TABLE recipe
    ADD COLUMN changed_at timestamptz NOT NULL DEFAULT NOW();
ALTER TABLE brew
    ADD COLUMN changed_at timestamptz NOT NULL DEFAULT NOW();

-- Sets both times, and refuses an edit that was made before the stored one. The transaction says when
-- the edit was made in the setting tazza.edited_at; without it that is now, and it always wins.
CREATE FUNCTION stamp_edit() RETURNS trigger
    LANGUAGE plpgsql AS
$$
DECLARE
    edited_at timestamptz := NULLIF(CURRENT_SETTING('tazza.edited_at', TRUE), '')::timestamptz;
BEGIN
    IF TG_OP = 'UPDATE' AND edited_at < OLD.updated_at THEN
        RAISE EXCEPTION USING ERRCODE = 'TZ001', MESSAGE = FORMAT('a later edit of this %s is stored', TG_TABLE_NAME);
    END IF;
    -- A clock that is ahead must not keep later edits out.
    NEW.updated_at := LEAST(edited_at, NOW());
    NEW.changed_at := NOW();
    RETURN NEW;
END;
$$;

CREATE TRIGGER roaster_stamp_edit
    BEFORE INSERT OR UPDATE
    ON roaster
    FOR EACH ROW
EXECUTE FUNCTION stamp_edit();

CREATE TRIGGER bean_stamp_edit
    BEFORE INSERT OR UPDATE
    ON bean
    FOR EACH ROW
EXECUTE FUNCTION stamp_edit();

CREATE TRIGGER method_stamp_edit
    BEFORE INSERT OR UPDATE
    ON method
    FOR EACH ROW
EXECUTE FUNCTION stamp_edit();

CREATE TRIGGER grinder_stamp_edit
    BEFORE INSERT OR UPDATE
    ON grinder
    FOR EACH ROW
EXECUTE FUNCTION stamp_edit();

CREATE TRIGGER brewer_stamp_edit
    BEFORE INSERT OR UPDATE
    ON brewer
    FOR EACH ROW
EXECUTE FUNCTION stamp_edit();

CREATE TRIGGER image_stamp_edit
    BEFORE INSERT OR UPDATE
    ON image
    FOR EACH ROW
EXECUTE FUNCTION stamp_edit();

CREATE TRIGGER user_grinder_stamp_edit
    BEFORE INSERT OR UPDATE
    ON user_grinder
    FOR EACH ROW
EXECUTE FUNCTION stamp_edit();

CREATE TRIGGER user_brewer_stamp_edit
    BEFORE INSERT OR UPDATE
    ON user_brewer
    FOR EACH ROW
EXECUTE FUNCTION stamp_edit();

CREATE TRIGGER bag_stamp_edit
    BEFORE INSERT OR UPDATE
    ON bag
    FOR EACH ROW
EXECUTE FUNCTION stamp_edit();

CREATE TRIGGER recipe_stamp_edit
    BEFORE INSERT OR UPDATE
    ON recipe
    FOR EACH ROW
EXECUTE FUNCTION stamp_edit();

CREATE TRIGGER brew_stamp_edit
    BEFORE INSERT OR UPDATE
    ON brew
    FOR EACH ROW
EXECUTE FUNCTION stamp_edit();

CREATE INDEX user_grinder_owner_id_changed_at_idx ON user_grinder (owner_id, changed_at);
CREATE INDEX user_brewer_owner_id_changed_at_idx ON user_brewer (owner_id, changed_at);
CREATE INDEX bag_owner_id_changed_at_idx ON bag (owner_id, changed_at);
CREATE INDEX recipe_owner_id_changed_at_idx ON recipe (owner_id, changed_at);
CREATE INDEX brew_owner_id_changed_at_idx ON brew (owner_id, changed_at);

-- As before, with when the row that refers to it changed.
CREATE OR REPLACE VIEW catalog_use (kind, id, user_id, changed_at) AS
SELECT 'roaster', roaster_id, created_by, changed_at
FROM bean
WHERE roaster_id IS NOT NULL
  AND deleted_at IS NULL
UNION ALL
SELECT 'bean', bean_id, owner_id, changed_at
FROM bag
WHERE deleted_at IS NULL
UNION ALL
SELECT 'bean', bean_id, owner_id, changed_at
FROM brew
WHERE deleted_at IS NULL
UNION ALL
SELECT 'bean', bean_id, owner_id, changed_at
FROM recipe
WHERE bean_id IS NOT NULL
  AND deleted_at IS NULL
UNION ALL
SELECT 'bean', o.bean_id, u.owner_id, u.changed_at
FROM grind_offset o
         JOIN user_grinder u ON u.id = o.user_grinder_id
WHERE u.deleted_at IS NULL
UNION ALL
SELECT 'grinder', grinder_id, owner_id, changed_at
FROM user_grinder
WHERE deleted_at IS NULL
UNION ALL
SELECT 'grinder', g.grinder_id, r.owner_id, r.changed_at
FROM grind_range g
         JOIN recipe r ON r.id = g.recipe_id
WHERE r.deleted_at IS NULL
UNION ALL
SELECT 'brewer', brewer_id, owner_id, changed_at
FROM user_brewer
WHERE deleted_at IS NULL
UNION ALL
SELECT 'brewer', brewer_id, owner_id, changed_at
FROM recipe
WHERE brewer_id IS NOT NULL
  AND deleted_at IS NULL
UNION ALL
SELECT 'image', image_id, created_by, changed_at
FROM bean
WHERE image_id IS NOT NULL
  AND deleted_at IS NULL
UNION ALL
SELECT 'image', logo_image_id, created_by, changed_at
FROM roaster
WHERE logo_image_id IS NOT NULL
  AND deleted_at IS NULL;
