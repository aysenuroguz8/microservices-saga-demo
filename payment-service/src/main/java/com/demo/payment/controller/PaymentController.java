package com.demo.payment.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    @PostMapping("/charge")
    public ResponseEntity<PaymentResponse> charge(@RequestBody PaymentRequest request) {
        log.info("[PAYMENT] İstek - orderId={}, customerId={}",
                request.orderId(), request.customerId());

        // "customer-fail" → saga compensating transaction testini tetikler
        if ("customer-fail".equals(request.customerId())) {
            log.warn("[PAYMENT] Reddedildi - yetersiz bakiye");
            return ResponseEntity.ok(
                    new PaymentResponse(false, null, "Yetersiz bakiye")
            );
        }

        // 500₺ üzeri siparişlerde limit hatası
        if (request.amount().compareTo(new BigDecimal("500")) > 0) {
            log.warn("[PAYMENT] Reddedildi - limit aşıldı");
            return ResponseEntity.ok(
                    new PaymentResponse(false, null, "Günlük limit aşıldı")
            );
        }

        String txId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("[PAYMENT] Başarılı - txId={}", txId);
        return ResponseEntity.ok(new PaymentResponse(true, txId, "Ödeme alındı"));
    }

    record PaymentRequest(String orderId, String customerId, BigDecimal amount) {}
    record PaymentResponse(boolean success, String transactionId, String message) {}
}