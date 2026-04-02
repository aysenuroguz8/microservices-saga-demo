package com.demo.order.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.math.BigDecimal;

@FeignClient(
        name = "payment-service",
        url = "${payment.service.url}",
        fallback = PaymentFeignClient.PaymentFallback.class
)
public interface PaymentFeignClient {

    @PostMapping("/api/payments/charge")
    PaymentResponse charge(@RequestBody PaymentRequest request);

    record PaymentRequest(String orderId, String customerId, BigDecimal amount) {}
    record PaymentResponse(boolean success, String transactionId, String message) {}

    class PaymentFallback implements PaymentFeignClient {
        @Override
        public PaymentResponse charge(PaymentRequest request) {
            return new PaymentResponse(false, null, "Payment service unavailable");
        }
    }
}