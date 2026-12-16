INSERT INTO roaster (id, name, country, website, created_by)
VALUES ($1, $2, $3, $4, $5)
RETURNING id, name, country, website, created_by, created_at AS "created_at: jiff_sqlx::Timestamp", updated_at AS "updated_at: jiff_sqlx::Timestamp"
