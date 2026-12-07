package com.shopsphere.backend.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderEventController {

    private final JdbcTemplate jdbcTemplate;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OrderEventController(JdbcTemplate jdbcTemplate, KafkaTemplate<String, String> kafkaTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.kafkaTemplate = kafkaTemplate;
    }

    // Reads one order from the database and sends it to the "orders" topic
    @PostMapping("/{orderId}/publish")
    public Map<String, String> publish(@PathVariable long orderId) {
        Map<String, Object> order = jdbcTemplate.queryForMap(
                "SELECT id, customer_id, total_amount, payment_status FROM orders WHERE id = ?", orderId);

        String key = String.valueOf(order.get("customer_id"));     // the message key: which customer
        String event = String.format(
                "{\"orderId\":%s,\"customerId\":%s,\"total\":%s,\"paymentStatus\":\"%s\"}",
                order.get("id"), order.get("customer_id"), order.get("total_amount"), order.get("payment_status"));

        kafkaTemplate.send("orders", key, event);                 // drop it in the "orders" group
        return Map.of("published", event);
    }
}