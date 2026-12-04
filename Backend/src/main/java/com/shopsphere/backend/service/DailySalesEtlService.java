package com.shopsphere.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class DailySalesEtlService {

    private static final Logger log = LoggerFactory.getLogger(DailySalesEtlService.class);

    // E: FROM orders   T: GROUP BY day + COUNT   L: INSERT INTO daily_sales
    private static final String ETL_SQL = """
            INSERT INTO daily_sales (sales_date, total_orders, paid_orders, failed_orders, refunded_orders, paid_amount)
            SELECT order_time::date,
                   COUNT(*),
                   COUNT(*) FILTER (WHERE payment_status = 'PAID'),
                   COUNT(*) FILTER (WHERE payment_status = 'FAILED'),
                   COUNT(*) FILTER (WHERE payment_status = 'REFUNDED'),
                   COALESCE(SUM(total_amount) FILTER (WHERE payment_status = 'PAID'), 0)
            FROM orders
            GROUP BY order_time::date
            ON CONFLICT (sales_date) DO UPDATE SET
                total_orders    = EXCLUDED.total_orders,
                paid_orders     = EXCLUDED.paid_orders,
                failed_orders   = EXCLUDED.failed_orders,
                refunded_orders = EXCLUDED.refunded_orders,
                paid_amount     = EXCLUDED.paid_amount,
                loaded_at       = now()
            """;

    private final JdbcTemplate jdbcTemplate;

    public DailySalesEtlService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public Map<String, Object> run() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("daysLoaded", jdbcTemplate.update(ETL_SQL));

        // 1. Count: 20 boxes packed, 20 boxes arrived?
        long rawOrders = queryLong("SELECT COUNT(*) FROM orders");
        long reportOrders = queryLong("SELECT COALESCE(SUM(total_orders), 0) FROM daily_sales");
        boolean countOk = rawOrders == reportOrders;
        result.put("countCheck", check(countOk, "raw " + rawOrders + ", report " + reportOrders));

        // 2. Amount: same money in as out?
        BigDecimal rawPaid = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE payment_status = 'PAID'", BigDecimal.class);
        BigDecimal reportPaid = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(paid_amount), 0) FROM daily_sales", BigDecimal.class);
        boolean amountOk = rawPaid.compareTo(reportPaid) == 0;
        result.put("amountCheck", check(amountOk, "raw " + rawPaid + ", report " + reportPaid));

        // 3. Nulls: any box with no label?
        long badRows = queryLong(
                "SELECT COUNT(*) FROM orders WHERE customer_id IS NULL OR order_time IS NULL OR total_amount IS NULL");
        result.put("nullCheck", check(badRows == 0, badRows + " orders with missing values"));

        // 4. Duplicates: any day counted twice?
        long duplicateDays = queryLong("SELECT COUNT(*) - COUNT(DISTINCT sales_date) FROM daily_sales");
        result.put("duplicateCheck", check(duplicateDays == 0, duplicateDays + " duplicate days"));

        boolean allOk = countOk && amountOk && badRows == 0 && duplicateDays == 0;
        result.put("status", allOk ? "PASSED" : "FAILED");

        if (allOk) {
            log.info("Daily sales ETL passed: {}", result);
        } else {
            // Undo the load: better no report than a wrong report
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            log.warn("Daily sales ETL FAILED, load rolled back: {}", result);
        }
        return result;
    }

    private long queryLong(String sql) {
        return jdbcTemplate.queryForObject(sql, Long.class);
    }

    private static String check(boolean ok, String detail) {
        return (ok ? "PASSED" : "FAILED") + " (" + detail + ")";
    }
}