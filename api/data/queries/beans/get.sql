select id, roaster_id, name, origin_country, process, variety, roast_level,
       flavor_notes,
       array(select tag_id from bean_flavor_tag t where t.bean_id = bean.id
             order by tag_id) as "flavor_tags!",
       is_blend, barcode, created_by, created_at, updated_at
from bean
where id = $1 and deleted_at is null
