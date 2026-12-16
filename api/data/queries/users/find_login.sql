select id, password_hash
from app_user
where lower(username) = lower($1) and deleted_at is null
