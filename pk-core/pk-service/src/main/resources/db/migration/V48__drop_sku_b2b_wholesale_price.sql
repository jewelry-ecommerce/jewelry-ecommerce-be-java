-- Thesis: bỏ giá sỉ B2B trên SKU (không dùng storefront B2C).
ALTER TABLE product_skus DROP CONSTRAINT IF EXISTS ck_product_skus_b2b;
ALTER TABLE product_skus DROP COLUMN IF EXISTS b2b_wholesale_price;
