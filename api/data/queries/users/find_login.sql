SELECT id, password_hash
FROM app_user
WHERE LOWER(username) = LOWER($1)
  AND deleted_at IS NULL
