SELECT user_grinder_id,
       method_id,
       grind_main,
       grind_fine,
       set_at AS "set_at: jiff_sqlx::Timestamp",
       (SELECT COALESCE(JSONB_AGG(JSONB_BUILD_OBJECT('bean_id', o.bean_id, 'amount', o.amount) ORDER BY o.bean_id), '[]')
        FROM grind_offset o
        WHERE o.user_grinder_id = r.user_grinder_id
          AND o.method_id = r.method_id) AS "bean_offsets!: Json<Vec<BeanOffset>>"
FROM grind_reference r
WHERE user_grinder_id = ANY ($1)
ORDER BY user_grinder_id, method_id
