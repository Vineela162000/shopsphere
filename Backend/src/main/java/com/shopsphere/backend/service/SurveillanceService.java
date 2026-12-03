package com.shopsphere.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Runs the surveillance rules. Each rule is one SQL statement that finds suspicious
// orders and writes them into the alerts table.
//
// Why plain SQL (JdbcTemplate) here and not JPA? The rules scan thousands of orders.
// Letting the database do the work in one statement is much faster than loading
// every order into Java. Data teams write rules like this all the time.
@Service
public class SurveillanceService {

    private static final Logger log = LoggerFactory.getLogger(SurveillanceService.class);

    // A rule = a name + the SQL that creates its alerts
    private record Rule(String code, String sql) { }

    // "ON CONFLICT (rule_code, order_id) DO NOTHING" = idempotency:
    // if this rule already flagged this order, skip it instead of creating a duplicate.
    private static final List<Rule> RULES = List.of(

        // Rule A: one PAID order far bigger than this customer's usual paid orders
        new Rule("BIG_ORDER", """
            INSERT INTO alerts (rule_code, customer_id, order_id, severity, details)
            SELECT 'BIG_ORDER', customer_id, id, 'HIGH',
                   'Order total ' || total_amount || ' is ' || round(total_amount / avg_other, 1)
                   || 'x this customer''s average paid order (' || round(avg_other, 2) || ')'
            FROM (
                SELECT id, customer_id, total_amount,
                       -- average of this customer's OTHER paid orders (this order left out)
                       (SUM(total_amount) OVER w - total_amount) / NULLIF(COUNT(*) OVER w - 1, 0) AS avg_other,
                       COUNT(*) OVER w AS paid_orders
                FROM orders
                WHERE payment_status = 'PAID'
                WINDOW w AS (PARTITION BY customer_id)
            ) AS t
            WHERE paid_orders >= 4                -- enough history to know what "normal" is
              AND total_amount >= 5 * avg_other   -- at least 5x the usual
              AND total_amount >= 200000          -- and big in absolute terms
            ON CONFLICT (rule_code, order_id) DO NOTHING
            """),

        // Rule B: 5 or more orders from one customer within 10 minutes
        new Rule("RAPID_ORDERS", """
            INSERT INTO alerts (rule_code, customer_id, order_id, severity, details)
            SELECT 'RAPID_ORDERS', customer_id, id, 'MEDIUM',
                   'At least 5 orders from this customer within 10 minutes (up to '
                   || to_char(order_time, 'YYYY-MM-DD HH24:MI') || ')'
            FROM (
                SELECT id, customer_id, order_time,
                       -- how many orders this customer placed in the 10 minutes up to this one
                       COUNT(*) OVER (PARTITION BY customer_id ORDER BY order_time
                                      RANGE BETWEEN INTERVAL '10 minutes' PRECEDING AND CURRENT ROW) AS orders_in_10_min
                FROM orders
            ) AS t
            WHERE orders_in_10_min = 5            -- flag the moment the burst reaches 5 (one alert per burst)
            ON CONFLICT (rule_code, order_id) DO NOTHING
            """),

        // Rule C: 3 failed payments from one customer within 30 minutes
        new Rule("FAILED_PAYMENTS", """
            INSERT INTO alerts (rule_code, customer_id, order_id, severity, details)
            SELECT 'FAILED_PAYMENTS', customer_id, id, 'HIGH',
                   '3 failed payments within 30 minutes (latest at '
                   || to_char(order_time, 'YYYY-MM-DD HH24:MI') || ')'
            FROM (
                SELECT id, customer_id, order_time,
                       COUNT(*) OVER (PARTITION BY customer_id ORDER BY order_time
                                      RANGE BETWEEN INTERVAL '30 minutes' PRECEDING AND CURRENT ROW) AS failed_in_30_min
                FROM orders
                WHERE payment_status = 'FAILED'
            ) AS t
            WHERE failed_in_30_min = 3
            ON CONFLICT (rule_code, order_id) DO NOTHING
            """),

        // Rule D: a new account (under 7 days old) places a big order between midnight and 5 am
        new Rule("NEW_ACCOUNT_NIGHT", """
            INSERT INTO alerts (rule_code, customer_id, order_id, severity, details)
            SELECT 'NEW_ACCOUNT_NIGHT', o.customer_id, o.id, 'MEDIUM',
                   'Order of ' || o.total_amount || ' at ' || to_char(o.order_time, 'HH24:MI')
                   || ', only ' || (o.order_time::date - c.created_at::date) || ' day(s) after the account was created'
            FROM orders AS o
            JOIN customers AS c ON c.id = o.customer_id
            WHERE o.payment_status = 'PAID'
              AND o.order_time < c.created_at + INTERVAL '7 days'
              AND EXTRACT(HOUR FROM o.order_time) < 5
              AND o.total_amount >= 100000
            ON CONFLICT (rule_code, order_id) DO NOTHING
            """)
    );

    private final JdbcTemplate jdbcTemplate;

    // Spring Core (Dependency Injection): Spring Boot creates the JdbcTemplate for us
    public SurveillanceService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Runs every rule and returns how many NEW alerts each one created.
    // @Transactional: if one rule fails, none of this run's alerts are kept.
    @Transactional
    public Map<String, Integer> runAllRules() {
        Map<String, Integer> newAlerts = new LinkedHashMap<>();   // keeps the rules in order
        for (Rule rule : RULES) {
            int created = jdbcTemplate.update(rule.sql());         // returns how many rows were inserted
            newAlerts.put(rule.code(), created);
            log.info("Rule {} created {} new alert(s)", rule.code(), created);
        }
        return newAlerts;
    }
}
