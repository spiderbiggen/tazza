-- Resolves a token hash to its owner and records the use.
with t as (
    update api_token set last_used_at = now()
    where token_hash = $1 and deleted_at is null
    returning owner_id
)
select u.id as "id!", (u.role = 'admin') as "is_admin!"
from t
join app_user u on u.id = t.owner_id and u.deleted_at is null
