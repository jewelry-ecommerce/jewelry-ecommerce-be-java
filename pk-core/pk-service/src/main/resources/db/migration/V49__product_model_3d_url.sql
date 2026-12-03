-- GLB/glTF URL for AI Stylist "Xem 3D" (optional per SPU).
ALTER TABLE products
    ADD COLUMN IF NOT EXISTS model_3d_url VARCHAR(500);

COMMENT ON COLUMN products.model_3d_url IS 'Public URL to product .glb for web 3D viewer (try-on Xem 3D)';
