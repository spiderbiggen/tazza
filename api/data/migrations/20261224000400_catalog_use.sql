-- Everything that refers to a shared catalog row, with the user it belongs to (NULL when built in).
-- A new table that refers to the catalog belongs here and needs the trigger below.
CREATE VIEW catalog_use (kind, id, user_id) AS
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
  AND deleted_at IS NULL;

-- Deletes are soft, so a foreign key also accepts a deleted row. This fails like a foreign key for
-- those. The lock waits for a delete that is going on, and holds off one that starts.
CREATE FUNCTION require_live() RETURNS trigger
    LANGUAGE plpgsql AS
$$
DECLARE
    target  uuid;
    is_live bool;
BEGIN
    EXECUTE FORMAT('SELECT ($1).%I', TG_ARGV[0]) INTO target USING NEW;
    IF target IS NULL THEN
        RETURN NULL;
    END IF;
    EXECUTE FORMAT('SELECT TRUE FROM %I WHERE id = $1 AND deleted_at IS NULL FOR KEY SHARE', TG_ARGV[1])
        INTO is_live USING target;
    IF is_live IS NULL THEN
        RAISE foreign_key_violation USING MESSAGE = FORMAT('%s of %s is deleted', TG_ARGV[0], TG_TABLE_NAME);
    END IF;
    RETURN NULL;
END;
$$;

CREATE TRIGGER bean_roaster_id_live
    AFTER INSERT OR UPDATE OF roaster_id
    ON bean
    FOR EACH ROW
EXECUTE FUNCTION require_live('roaster_id', 'roaster');

CREATE TRIGGER bag_bean_id_live
    AFTER INSERT OR UPDATE OF bean_id
    ON bag
    FOR EACH ROW
EXECUTE FUNCTION require_live('bean_id', 'bean');

CREATE TRIGGER brew_bean_id_live
    AFTER INSERT OR UPDATE OF bean_id
    ON brew
    FOR EACH ROW
EXECUTE FUNCTION require_live('bean_id', 'bean');

CREATE TRIGGER recipe_bean_id_live
    AFTER INSERT OR UPDATE OF bean_id
    ON recipe
    FOR EACH ROW
EXECUTE FUNCTION require_live('bean_id', 'bean');

CREATE TRIGGER recipe_brewer_id_live
    AFTER INSERT OR UPDATE OF brewer_id
    ON recipe
    FOR EACH ROW
EXECUTE FUNCTION require_live('brewer_id', 'brewer');

CREATE TRIGGER grind_range_grinder_id_live
    AFTER INSERT OR UPDATE OF grinder_id
    ON grind_range
    FOR EACH ROW
EXECUTE FUNCTION require_live('grinder_id', 'grinder');

CREATE TRIGGER grind_offset_bean_id_live
    AFTER INSERT OR UPDATE OF bean_id
    ON grind_offset
    FOR EACH ROW
EXECUTE FUNCTION require_live('bean_id', 'bean');

CREATE TRIGGER user_grinder_grinder_id_live
    AFTER INSERT OR UPDATE OF grinder_id
    ON user_grinder
    FOR EACH ROW
EXECUTE FUNCTION require_live('grinder_id', 'grinder');

CREATE TRIGGER user_brewer_brewer_id_live
    AFTER INSERT OR UPDATE OF brewer_id
    ON user_brewer
    FOR EACH ROW
EXECUTE FUNCTION require_live('brewer_id', 'brewer');
