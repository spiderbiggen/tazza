UPDATE user_grinder
SET updated_at = NOW()
WHERE id = $1
