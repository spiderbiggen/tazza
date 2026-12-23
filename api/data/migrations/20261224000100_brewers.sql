-- Shared catalog: brewer models. temp_control tells whether the brew temperature is known: none (it
-- is not), fixed (one setting) or adjustable (the user chooses it, also with a kettle).
CREATE TABLE brewer
(
    id           uuid        NOT NULL PRIMARY KEY,
    brand        text        NOT NULL,
    name         text        NOT NULL,
    aliases      text[]      NOT NULL DEFAULT '{}',
    category     text        NOT NULL CHECK (category IN ('espresso', 'filter', 'immersion', 'other')),
    temp_control text        NOT NULL CHECK (temp_control IN ('none', 'fixed', 'adjustable')),
    notes        text,
    created_by   uuid REFERENCES app_user (id),
    created_at   timestamptz NOT NULL DEFAULT NOW(),
    updated_at   timestamptz NOT NULL DEFAULT NOW(),
    deleted_at   timestamptz
);

INSERT INTO brewer (id, brand, name, aliases, category, temp_control, notes)
VALUES ('019b4300-0000-7000-8000-000000000201', 'Sage', 'the Bambino Plus', '{"Breville the Bambino Plus"}',
        'espresso', 'none', '54 mm basket'),
       ('019b4300-0000-7000-8000-000000000202', 'Gaggia', 'Classic Pro', '{}', 'espresso', 'fixed', '58 mm basket'),
       ('019b4300-0000-7000-8000-000000000203', 'Hario', 'V60 02', '{}', 'filter', 'adjustable', NULL),
       ('019b4300-0000-7000-8000-000000000204', 'AeroPress', 'Original', '{}', 'immersion', 'adjustable', NULL),
       ('019b4300-0000-7000-8000-000000000205', 'Bodum', 'Chambord 1 L', '{}', 'immersion', 'adjustable', NULL);

-- A brewer someone owns. Personal, so it carries owner_id.
CREATE TABLE user_brewer
(
    id         uuid        NOT NULL PRIMARY KEY,
    owner_id   uuid        NOT NULL REFERENCES app_user (id),
    brewer_id  uuid        NOT NULL REFERENCES brewer (id),
    nickname   text,
    notes      text,
    created_at timestamptz NOT NULL DEFAULT NOW(),
    updated_at timestamptz NOT NULL DEFAULT NOW(),
    deleted_at timestamptz
);

CREATE INDEX user_brewer_owner_id_idx ON user_brewer (owner_id);

-- Kept when the brewer is deleted: the log does not change when gear does.
ALTER TABLE brew
    ADD COLUMN user_brewer_id uuid REFERENCES user_brewer (id);
