insert into bean_flavor_tag (bean_id, tag_id)
select $1, tag from unnest($2::text[]) as tag group by tag
