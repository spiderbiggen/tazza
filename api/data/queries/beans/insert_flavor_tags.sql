INSERT INTO bean_flavor_tag (bean_id, tag_id)
SELECT $1, tag
FROM UNNEST($2::text[]) AS tag
GROUP BY tag
