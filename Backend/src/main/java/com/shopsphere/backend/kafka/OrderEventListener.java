package com.shopsphere.backend.kafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);

    private final JdbcTemplate jdbcTemplate;

    public OrderEventListener(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @KafkaListener(topics = "orders", groupId = "surveillance")
    public void onOrderEvent(ConsumerRecord<String, String> message) {
        log.info("Received order event: partition={} offset={} key={} value={}",
                message.partition(), message.offset(), message.key(), message.value());

        // Postgres reads the JSON. The PRIMARY KEY on order_id blocks duplicates.
        int inserted = jdbcTemplate.update("""
                INSERT INTO order_alerts (order_id, customer_id, amount)
                SELECT (e->>'orderId')::bigint, (e->>'customerId')::bigint, (e->>'total')::numeric
                FROM (SELECT ?::jsonb AS e) AS msg
                ON CONFLICT (order_id) DO NOTHING
                """, message.value());

        if (inserted == 1) {
            log.info("Alert created (offset {})", message.offset());
        } else {
            log.info("Duplicate skipped (offset {})", message.offset());
        }
    }
}