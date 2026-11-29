-- Đổi mã đơn DH… → JW+ddMMyyyy+suffix chỉ khi CHƯA có tracking GHN.
-- Đơn đã tạo vận đơn GHN (tracking_code khác rỗng) giữ nguyên để sync/webhook không lệch.

CREATE TEMP TABLE tmp_order_code_map (
    order_id   BIGINT PRIMARY KEY,
    old_code   VARCHAR(60) NOT NULL,
    new_code   VARCHAR(60) NOT NULL
) ON COMMIT DROP;

INSERT INTO tmp_order_code_map (order_id, old_code, new_code)
SELECT o.id,
       o.code,
       'JW'
           || to_char((COALESCE(o.placed_at, o.created_date, NOW()) AT TIME ZONE 'Asia/Ho_Chi_Minh'), 'DDMMYYYY')
           || lpad((o.id % 10000)::text, 4, '0')
FROM orders o
WHERE o.code LIKE 'DH%'
  AND (o.tracking_code IS NULL OR btrim(o.tracking_code) = '');

-- Tránh trùng new_code với đơn đã tồn tại / lẫn nhau trong batch.
UPDATE tmp_order_code_map m
SET new_code = m.new_code || lpad((m.order_id % 100)::text, 2, '0')
WHERE EXISTS (
    SELECT 1 FROM orders x WHERE x.code = m.new_code AND x.id <> m.order_id
)
   OR EXISTS (
    SELECT 1 FROM tmp_order_code_map o2
    WHERE o2.new_code = m.new_code AND o2.order_id < m.order_id
);

UPDATE orders o
SET code = m.new_code
FROM tmp_order_code_map m
WHERE o.id = m.order_id;

UPDATE order_idempotency_keys k
SET order_code = m.new_code
FROM tmp_order_code_map m
WHERE k.order_code = m.old_code;

UPDATE customer_requests r
SET order_code = m.new_code
FROM tmp_order_code_map m
WHERE r.order_code = m.old_code;
