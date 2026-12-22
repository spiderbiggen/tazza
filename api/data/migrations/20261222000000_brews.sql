-- Shared catalog: built-in brew methods. The category groups methods that brew alike.
CREATE TABLE method
(
    id         uuid        NOT NULL PRIMARY KEY,
    name       text        NOT NULL,
    category   text        NOT NULL CHECK (category IN ('espresso', 'filter', 'immersion', 'other')),
    created_at timestamptz NOT NULL DEFAULT NOW(),
    updated_at timestamptz NOT NULL DEFAULT NOW(),
    deleted_at timestamptz
);

INSERT INTO method (id, name, category)
VALUES ('019b4300-0000-7000-8000-000000000001', 'Espresso', 'espresso'),
       ('019b4300-0000-7000-8000-000000000002', 'Pour-over', 'filter'),
       ('019b4300-0000-7000-8000-000000000003', 'AeroPress', 'immersion'),
       ('019b4300-0000-7000-8000-000000000004', 'French press', 'immersion');

-- Shared catalog: grinder models. Built-in rows have no created_by, since they are older than the
-- first user. A coarse_fine grinder has a second dial with a range of its own.
CREATE TABLE grinder
(
    id           uuid             NOT NULL PRIMARY KEY,
    brand        text             NOT NULL,
    name         text             NOT NULL,
    aliases      text[]           NOT NULL DEFAULT '{}',
    burr_tag     text,
    setting_type text             NOT NULL CHECK (setting_type IN ('single', 'clicks', 'coarse_fine')),
    finer_is     text             NOT NULL CHECK (finer_is IN ('lower', 'higher')),
    min_main     double precision NOT NULL,
    max_main     double precision NOT NULL CHECK (max_main > min_main),
    step_main    double precision NOT NULL CHECK (step_main > 0),
    min_fine     double precision,
    max_fine     double precision CHECK (max_fine > min_fine),
    step_fine    double precision CHECK (step_fine > 0),
    created_by   uuid REFERENCES app_user (id),
    created_at   timestamptz      NOT NULL DEFAULT NOW(),
    updated_at   timestamptz      NOT NULL DEFAULT NOW(),
    deleted_at   timestamptz,
    CONSTRAINT grinder_fine_range_check
        CHECK (NUM_NONNULLS(min_fine, max_fine, step_fine) = CASE setting_type WHEN 'coarse_fine' THEN 3 ELSE 0 END)
);

INSERT INTO grinder (id, brand, name, aliases, burr_tag, setting_type, finer_is, min_main, max_main, step_main)
VALUES ('019b4300-0000-7000-8000-000000000101', 'Sage', 'the Smart Grinder Pro',
        '{"Breville the Smart Grinder Pro"}', 'conical', 'single', 'lower', 1, 60, 1);

-- Personal tables: carry owner_id.
CREATE TABLE user_grinder
(
    id            uuid        NOT NULL PRIMARY KEY,
    owner_id      uuid        NOT NULL REFERENCES app_user (id),
    grinder_id    uuid        NOT NULL REFERENCES grinder (id),
    nickname      text,
    calibrated_at timestamptz,
    notes         text,
    created_at    timestamptz NOT NULL DEFAULT NOW(),
    updated_at    timestamptz NOT NULL DEFAULT NOW(),
    deleted_at    timestamptz
);

CREATE INDEX user_grinder_owner_id_idx ON user_grinder (owner_id);

CREATE TABLE brew
(
    id              uuid             NOT NULL PRIMARY KEY,
    owner_id        uuid             NOT NULL REFERENCES app_user (id),
    brewed_at       timestamptz      NOT NULL,
    bean_id         uuid             NOT NULL REFERENCES bean (id),
    user_grinder_id uuid             NOT NULL REFERENCES user_grinder (id),
    method_id       uuid             NOT NULL REFERENCES method (id),
    grind_main      double precision NOT NULL,
    grind_fine      double precision,
    dose_g          double precision NOT NULL CHECK (dose_g > 0),
    yield_g         double precision CHECK (yield_g > 0),
    water_g         double precision CHECK (water_g > 0),
    water_temp_c    double precision CHECK (water_temp_c BETWEEN 0 AND 100),
    time_s          double precision CHECK (time_s > 0),
    rating          text CHECK (rating IN ('sour', 'balanced', 'bitter')),
    score           smallint CHECK (score BETWEEN 1 AND 5),
    taste_tags      text[]           NOT NULL DEFAULT '{}',
    notes           text,
    created_at      timestamptz      NOT NULL DEFAULT NOW(),
    updated_at      timestamptz      NOT NULL DEFAULT NOW(),
    deleted_at      timestamptz
);

-- A bean's history, and later the latest brews behind a grind nudge.
CREATE INDEX brew_history_idx ON brew (owner_id, bean_id, user_grinder_id, method_id, brewed_at DESC);
