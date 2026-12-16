update api_token set deleted_at = now(), updated_at = now()
where id = $1 and owner_id = $2 and deleted_at is null
