-- Thread reply cho đánh giá: CUSTOMER / ADMIN xen kẽ (khách 1 lần mỗi lượt admin).
CREATE SEQUENCE IF NOT EXISTS product_review_replies_id_seq;

CREATE TABLE IF NOT EXISTS product_review_replies (
    id              BIGINT PRIMARY KEY DEFAULT nextval('product_review_replies_id_seq'),
    review_id       BIGINT NOT NULL REFERENCES product_reviews (id) ON DELETE CASCADE,
    author_type     VARCHAR(16) NOT NULL,
    author_user_id  BIGINT,
    author_name     VARCHAR(120) NOT NULL DEFAULT '',
    message         TEXT NOT NULL,
    created_id      BIGINT,
    created_date    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_id      BIGINT,
    updated_date    TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_product_review_replies_review
    ON product_review_replies (review_id, created_date ASC);

ALTER SEQUENCE product_review_replies_id_seq OWNED BY product_review_replies.id;

-- Migrate legacy admin_reply → thread (nếu còn).
INSERT INTO product_review_replies (review_id, author_type, author_name, message, created_date)
SELECT r.id, 'ADMIN', 'Cửa hàng', r.admin_reply, COALESCE(r.updated_date, r.created_date, NOW())
FROM product_reviews r
WHERE r.admin_reply IS NOT NULL
  AND TRIM(r.admin_reply) <> ''
  AND NOT EXISTS (
      SELECT 1 FROM product_review_replies x WHERE x.review_id = r.id AND x.author_type = 'ADMIN'
  );
