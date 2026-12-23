-- The offsets go with it.
DELETE
FROM grind_reference
WHERE user_grinder_id = $1
