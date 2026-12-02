ALTER TABLE payments
    ADD COLUMN payway_qr_string TEXT,
    ADD COLUMN payway_qr_image TEXT,
    ADD COLUMN payway_qr_deeplink TEXT,
    ADD COLUMN payway_qr_app_store VARCHAR(255),
    ADD COLUMN payway_qr_play_store VARCHAR(255),
    ADD COLUMN payway_qr_expires_at TIMESTAMP;
