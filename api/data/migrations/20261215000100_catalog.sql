-- Shared catalog tables: carry created_by.
CREATE TABLE roaster
(
    id         uuid        NOT NULL PRIMARY KEY,
    name       text        NOT NULL,
    country    text,
    website    text,
    created_by uuid        NOT NULL REFERENCES app_user (id),
    created_at timestamptz NOT NULL DEFAULT NOW(),
    updated_at timestamptz NOT NULL DEFAULT NOW(),
    deleted_at timestamptz
);

CREATE TABLE bean
(
    id             uuid        NOT NULL PRIMARY KEY,
    roaster_id     uuid REFERENCES roaster (id),
    name           text        NOT NULL,
    origin_country text,
    process        text,
    variety        text,
    roast_level    text,
    flavor_notes   text[]      NOT NULL DEFAULT '{}',
    is_blend       bool        NOT NULL DEFAULT FALSE,
    barcode        text,
    created_by     uuid        NOT NULL REFERENCES app_user (id),
    created_at     timestamptz NOT NULL DEFAULT NOW(),
    updated_at     timestamptz NOT NULL DEFAULT NOW(),
    deleted_at     timestamptz
);

CREATE INDEX bean_barcode_idx ON bean (barcode) WHERE barcode IS NOT NULL;
CREATE INDEX bean_roaster_id_idx ON bean (roaster_id);
CREATE INDEX bean_origin_country_idx ON bean (origin_country);

-- The fixed flavour vocabulary beans can be filtered by; free-text notes stay in bean.flavor_notes.
CREATE TABLE flavor_tag
(
    id         text     NOT NULL PRIMARY KEY,
    name       text     NOT NULL,
    sort_order smallint NOT NULL
);

INSERT INTO flavor_tag (id, name, sort_order)
VALUES ('fruity', 'Fruity', 1),
       ('floral', 'Floral', 2),
       ('sweet', 'Sweet', 3),
       ('nutty_cocoa', 'Nutty/Cocoa', 4),
       ('spicy', 'Spicy', 5),
       ('roasted', 'Roasted', 6);

CREATE TABLE bean_flavor_tag
(
    bean_id uuid NOT NULL REFERENCES bean (id),
    tag_id  text NOT NULL REFERENCES flavor_tag (id),
    PRIMARY KEY (bean_id, tag_id)
);

CREATE INDEX bean_flavor_tag_tag_id_idx ON bean_flavor_tag (tag_id);
