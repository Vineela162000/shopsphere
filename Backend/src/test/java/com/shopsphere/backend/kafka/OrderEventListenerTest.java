package com.shopsphere.backend.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class OrderEventListenerTest {

    @Autowired
    OrderEventListener listener;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void sameOrderTwice_createsOnlyOneAlert() {
        jdbcTemplate.update("DELETE FROM order_alerts WHERE order_id = 999999");
        String event = "{\"orderId\":999999,\"customerId\":42,\"total\":100.00,\"paymentStatus\":\"PAID\"}";

        // Same message arrives twice
        listener.onOrderEvent(new ConsumerRecord<>("orders", 0, 0L, "42", event));
        listener.onOrderEvent(new ConsumerRecord<>("orders", 0, 1L, "42", event));

        Integer alerts = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM order_alerts WHERE order_id = 999999", Integer.class);
        assertEquals(1, alerts);
    }
}