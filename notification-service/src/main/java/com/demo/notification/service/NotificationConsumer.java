package com.demo.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.util.Map;

@Slf4j
@Service
public class NotificationConsumer {

    @KafkaListener(
            topics = "order-events",
            groupId = "notification-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onOrderCreated(Map<String, Object> event) {
        log.info("╔══════════════════════════════════════");
        log.info("║ [BİLDİRİM] Sipariş Onaylandı");
        log.info("║ orderId    : {}", event.get("orderId"));
        log.info("║ customerId : {}", event.get("customerId"));
        log.info("║ tutar      : {}", event.get("totalAmount"));
        log.info("╚══════════════════════════════════════");
    }
}