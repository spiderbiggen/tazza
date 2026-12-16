select id, name, country, website, created_by, created_at, updated_at
from roaster
where id = $1 and deleted_at is null
