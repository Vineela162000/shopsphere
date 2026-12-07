package com.shopsphere.backend.kafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);

    // Reads every message on the "orders" topic, as the "surveillance" reader group
    @KafkaListener(topics = "orders", groupId = "surveillance")
    public void onOrderEvent(ConsumerRecord<String, String> record) {
        log.info("Received order event: partition={} offset={} key={} value={}",
                record.partition(), record.offset(), record.key(), record.value());
    }
}