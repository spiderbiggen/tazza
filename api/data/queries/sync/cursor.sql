-- A row gets its time when its transaction starts and is visible when it ends. The minute is for
-- those that are not visible yet.
SELECT NOW() - INTERVAL '1 minute' AS "cursor!: jiff_sqlx::Timestamp"
