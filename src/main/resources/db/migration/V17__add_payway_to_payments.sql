ALTER TYPE payment_method ADD VALUE IF NOT EXISTS 'payway';

ALTER TABLE payments
    ADD COLUMN payway_tran_id VARCHAR(20),
    ADD COLUMN payway_apv VARCHAR(50),
    ADD COLUMN payway_status VARCHAR(30);

CREATE UNIQUE INDEX ux_payments_payway_tran_id
    ON payments (payway_tran_id)
    WHERE payway_tran_id IS NOT NULL;
