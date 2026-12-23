-- The setting an owner normally uses for a method on their grinder. All rows of a grinder are
-- replaced at once, so they have no timestamps or soft delete; user_grinder.updated_at tells when.
CREATE TABLE grind_reference
(
    user_grinder_id uuid             NOT NULL REFERENCES user_grinder (id),
    method_id       uuid             NOT NULL REFERENCES method (id),
    grind_main      double precision NOT NULL,
    grind_fine      double precision,
    set_at          timestamptz      NOT NULL,
    PRIMARY KEY (user_grinder_id, method_id)
);

-- How far a bean is from the reference, on the dial that a nudge moves.
CREATE TABLE grind_offset
(
    user_grinder_id uuid             NOT NULL,
    method_id       uuid             NOT NULL,
    bean_id         uuid             NOT NULL REFERENCES bean (id),
    amount          double precision NOT NULL,
    PRIMARY KEY (user_grinder_id, method_id, bean_id),
    FOREIGN KEY (user_grinder_id, method_id) REFERENCES grind_reference (user_grinder_id, method_id) ON DELETE CASCADE
);
