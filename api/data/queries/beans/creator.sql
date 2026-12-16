select created_by from bean where id = $1 and deleted_at is null for update
