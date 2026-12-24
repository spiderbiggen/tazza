-- One purchase of a bean. Personal, so it carries owner_id.
CREATE TABLE bag
(
    id           uuid        NOT NULL PRIMARY KEY,
    owner_id     uuid        NOT NULL REFERENCES app_user (id),
    bean_id      uuid        NOT NULL REFERENCES bean (id),
    roasted_on   date,
    purchased_on date,
    weight_g     double precision CHECK (weight_g > 0),
    price_cents  integer CHECK (price_cents >= 0),
    opened_on    date,
    finished_on  date,
    notes        text,
    created_at   timestamptz NOT NULL DEFAULT NOW(),
    updated_at   timestamptz NOT NULL DEFAULT NOW(),
    deleted_at   timestamptz,
    CONSTRAINT bag_finished_after_opened_check CHECK (finished_on >= opened_on)
);

CREATE INDEX bag_owner_id_idx ON bag (owner_id);
CREATE INDEX bag_bean_id_idx ON bag (bean_id, roasted_on DESC);

-- Kept when the bag is deleted: the log does not change when gear does.
ALTER TABLE brew
    ADD COLUMN bag_id uuid REFERENCES bag (id);

CREATE INDEX brew_bag_id_idx ON brew (bag_id) WHERE bag_id IS NOT NULL;
