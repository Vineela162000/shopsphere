-- SHOP-022: one summary row per day, filled by the ETL job
CREATE TABLE daily_sales (
    sales_date      DATE          PRIMARY KEY,   -- one row per day, a day can't appear twice
    total_orders    INT           NOT NULL,      -- all orders that day
    paid_orders     INT           NOT NULL,
    failed_orders   INT           NOT NULL,
    refunded_orders INT           NOT NULL,
    paid_amount     NUMERIC(14,2) NOT NULL,      -- money from PAID orders only
    loaded_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),  -- when the ETL last wrote this row
    CONSTRAINT chk_daily_sales_counts
        CHECK (total_orders = paid_orders + failed_orders + refunded_orders)
);