select id, name, country, website, created_by, created_at, updated_at
from roaster
where deleted_at is null
order by name, id
