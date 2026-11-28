ALTER TABLE orders
    ADD COLUMN stock_applied BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE orders o
SET stock_applied = TRUE
WHERE EXISTS (
    SELECT 1
    FROM inventory_transactions it
    WHERE it.order_id = o.id
      AND it.reason = 'sale'
);
