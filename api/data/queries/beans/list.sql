-- A null parameter means "no filter". flavor_tags matches beans with any of the tags.
select id, roaster_id, name, origin_country, process, variety, roast_level,
       flavor_notes,
       array(select tag_id from bean_flavor_tag t where t.bean_id = bean.id
             order by tag_id) as "flavor_tags!",
       is_blend, barcode, created_by, created_at, updated_at
from bean
where deleted_at is null
  and ($1::text is null or barcode = $1)
  and ($2::text is null or roast_level = $2)
  and ($3::text is null or origin_country = $3)
  and ($4::text is null or process = $4)
  and ($5::text[] is null or exists (
        select 1 from bean_flavor_tag t
        where t.bean_id = bean.id and t.tag_id = any($5)))
order by name, id
