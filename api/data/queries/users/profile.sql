SELECT id, username, (role = 'admin') AS "is_admin!"
FROM app_user
WHERE id = $1
  AND deleted_at IS NULL
