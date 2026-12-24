-- Methods can be someone's own. The built-in ones have no owner.
ALTER TABLE method
    ADD COLUMN owner_id uuid REFERENCES app_user (id);

CREATE INDEX method_owner_id_idx ON method (owner_id);

-- More built-in grinders. The 1Zpresso counts single clicks from zero, so 1.1.0 on its dial is 110.
-- The Eureka counts on after a full turn of its dial, and its step is the smallest useful change.
INSERT INTO grinder (id, brand, name, burr_tag, setting_type, finer_is, min_main, max_main, step_main)
VALUES ('019b4300-0000-7000-8000-000000000102', 'Comandante', 'C40 MK4', 'conical', 'clicks', 'lower', 0, 50, 1),
       ('019b4300-0000-7000-8000-000000000103', '1Zpresso', 'J-Ultra', 'conical', 'clicks', 'lower', 0, 500, 1),
       ('019b4300-0000-7000-8000-000000000104', 'Eureka', 'Mignon Specialità', 'flat', 'single', 'lower', 0, 10, 0.1);

-- Brew recipes. Personal rows carry owner_id; the built-in ones have none and are always public.
-- target_g is the drink out for espresso and the water in for other methods. Nothing refers to a
-- step, so they are a JSON array of {type, at_s, to_g, note}.
CREATE TABLE recipe
(
    id            uuid             NOT NULL PRIMARY KEY,
    owner_id      uuid REFERENCES app_user (id),
    method_id     uuid             NOT NULL REFERENCES method (id),
    bean_id       uuid REFERENCES bean (id),
    brewer_id     uuid REFERENCES brewer (id),
    name          text             NOT NULL,
    dose_g        double precision NOT NULL CHECK (dose_g > 0),
    target_g      double precision NOT NULL CHECK (target_g > 0),
    water_temp_c  double precision CHECK (water_temp_c BETWEEN 0 AND 100),
    temp_note     text,
    time_s        double precision CHECK (time_s > 0),
    rest_from_day smallint CHECK (rest_from_day >= 0),
    rest_to_day   smallint CHECK (rest_to_day >= rest_from_day),
    steps         jsonb            NOT NULL DEFAULT '[]',
    notes         text,
    is_public     boolean          NOT NULL DEFAULT FALSE,
    created_at    timestamptz      NOT NULL DEFAULT NOW(),
    updated_at    timestamptz      NOT NULL DEFAULT NOW(),
    deleted_at    timestamptz,
    CONSTRAINT recipe_built_in_check CHECK (owner_id IS NOT NULL OR is_public),
    CONSTRAINT recipe_rest_check CHECK (NUM_NONNULLS(rest_from_day, rest_to_day) <> 1)
);

CREATE INDEX recipe_owner_id_idx ON recipe (owner_id);

-- The window of settings a recipe suggests on a grinder model, on its main dial. Part of the
-- recipe: replaced together with it, so it has no timestamps of its own.
CREATE TABLE grind_range
(
    recipe_id  uuid             NOT NULL REFERENCES recipe (id),
    grinder_id uuid             NOT NULL REFERENCES grinder (id),
    min_main   double precision NOT NULL,
    max_main   double precision NOT NULL CHECK (max_main >= min_main),
    PRIMARY KEY (recipe_id, grinder_id)
);

INSERT INTO recipe (id, method_id, brewer_id, name, dose_g, target_g,
                    water_temp_c, temp_note, time_s, rest_from_day, rest_to_day,
                    steps, is_public)
VALUES ('019b4300-0000-7000-8000-000000000301', '019b4300-0000-7000-8000-000000000001', NULL, 'Classic espresso', 18, 36,
        93, NULL, 28, 7, 28,
        '[{"type": "pre_infuse", "at_s": 0, "note": "Low pressure for 6 s"},
          {"type": "extract", "at_s": 6, "to_g": 8, "note": "Aim for a dark honey flow"},
          {"type": "stop", "at_s": 28, "to_g": 36}]', TRUE),
       ('019b4300-0000-7000-8000-000000000302', '019b4300-0000-7000-8000-000000000001', '019b4300-0000-7000-8000-000000000201', 'Bambino Plus espresso', 18, 36,
        NULL, 'Machine default', 28, 7, 28,
        '[]', TRUE),
       ('019b4300-0000-7000-8000-000000000303', '019b4300-0000-7000-8000-000000000002', NULL, 'Everyday pour-over', 15, 250,
        94, NULL, 165, 7, 28,
        '[{"type": "bloom", "at_s": 0, "to_g": 45, "note": "Wet all grounds, swirl"},
          {"type": "pour", "at_s": 40, "to_g": 150, "note": "Slow spiral from the centre out"},
          {"type": "pour", "at_s": 85, "to_g": 250, "note": "Gentle, keep the bed level"},
          {"type": "wait", "at_s": 130, "note": "Let it drain"}]', TRUE),
       ('019b4300-0000-7000-8000-000000000304', '019b4300-0000-7000-8000-000000000003', NULL, 'Everyday AeroPress', 14, 200,
        88, NULL, 150, 7, 28,
        '[{"type": "bloom", "at_s": 0, "to_g": 50, "note": "Stir once"},
          {"type": "pour", "at_s": 30, "to_g": 200},
          {"type": "stir", "at_s": 90, "note": "Then insert the plunger to stop the drip"},
          {"type": "press", "at_s": 120, "note": "Slow, about 30 s"}]', TRUE),
       ('019b4300-0000-7000-8000-000000000305', '019b4300-0000-7000-8000-000000000004', NULL, 'Classic French press', 30, 500,
        96, NULL, 300, 7, 28,
        '[{"type": "pour", "at_s": 0, "to_g": 500, "note": "In one go, lid on"},
          {"type": "stir", "at_s": 240, "note": "Break the crust and skim the foam"},
          {"type": "press", "at_s": 270, "note": "Gently, and decant at once"}]', TRUE);

INSERT INTO grind_range (recipe_id, grinder_id, min_main, max_main)
VALUES ('019b4300-0000-7000-8000-000000000301', '019b4300-0000-7000-8000-000000000101', 1, 30),
       ('019b4300-0000-7000-8000-000000000301', '019b4300-0000-7000-8000-000000000102', 10, 15),
       ('019b4300-0000-7000-8000-000000000301', '019b4300-0000-7000-8000-000000000103', 74, 154),
       ('019b4300-0000-7000-8000-000000000301', '019b4300-0000-7000-8000-000000000104', 2, 3),
       ('019b4300-0000-7000-8000-000000000302', '019b4300-0000-7000-8000-000000000101', 1, 30),
       ('019b4300-0000-7000-8000-000000000302', '019b4300-0000-7000-8000-000000000102', 10, 15),
       ('019b4300-0000-7000-8000-000000000302', '019b4300-0000-7000-8000-000000000103', 74, 154),
       ('019b4300-0000-7000-8000-000000000302', '019b4300-0000-7000-8000-000000000104', 2, 3),
       ('019b4300-0000-7000-8000-000000000303', '019b4300-0000-7000-8000-000000000101', 31, 48),
       ('019b4300-0000-7000-8000-000000000303', '019b4300-0000-7000-8000-000000000102', 22, 28),
       ('019b4300-0000-7000-8000-000000000303', '019b4300-0000-7000-8000-000000000103', 163, 284),
       ('019b4300-0000-7000-8000-000000000303', '019b4300-0000-7000-8000-000000000104', 5.5, 7),
       ('019b4300-0000-7000-8000-000000000304', '019b4300-0000-7000-8000-000000000102', 16, 22),
       ('019b4300-0000-7000-8000-000000000305', '019b4300-0000-7000-8000-000000000101', 55, 60),
       ('019b4300-0000-7000-8000-000000000305', '019b4300-0000-7000-8000-000000000102', 28, 36),
       ('019b4300-0000-7000-8000-000000000305', '019b4300-0000-7000-8000-000000000103', 281, 500);

-- Kept when the recipe is deleted: the log does not change when a recipe does.
ALTER TABLE brew
    ADD COLUMN recipe_id uuid REFERENCES recipe (id);
