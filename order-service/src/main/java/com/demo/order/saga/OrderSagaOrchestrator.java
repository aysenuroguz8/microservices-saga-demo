package com.demo.order.saga;

import com.demo.order.entity.Order;
import com.demo.order.event.OrderCreatedEvent;
import com.demo.order.feign.InventoryFeignClient;
import com.demo.order.feign.PaymentFeignClient;
import com.demo.order.service.OrderService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderSagaOrchestrator {

    private final OrderService orderService;
    private final InventoryFeignClient inventoryFeignClient;
    private final PaymentFeignClient paymentFeignClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @CircuitBreaker(name = "sagaOrchestrator", fallbackMethod = "sagaFallback")
    public SagaResult processOrder(SagaCommand command) {
        String orderId = null;
        try {
            // Adım 1: Siparişi kaydet
            log.info("[SAGA] Adım 1: Sipariş oluşturuluyor");
            Order order = orderService.create(command);
            orderId = order.getId();

            // Adım 2: Stok rezerve et
            log.info("[SAGA] Adım 2: Stok rezerve ediliyor");
            var reserveRequest = new InventoryFeignClient.ReserveRequest(
                    orderId,
                    command.items().stream()
                            .map(i -> new InventoryFeignClient.ItemRequest(i.productId(), i.quantity()))
                            .toList()
            );
            var reserveResponse = inventoryFeignClient.reserve(reserveRequest);

            if (!reserveResponse.success()) {
                compensate(orderId, CompensateStage.ORDER_CREATED);
                return SagaResult.failure(orderId, "Stok yetersiz: " + reserveResponse.message());
            }
            orderService.updateStatus(orderId, Order.OrderStatus.INVENTORY_RESERVED);

            // Adım 3: Ödemeyi al
            log.info("[SAGA] Adım 3: Ödeme alınıyor");
            orderService.updateStatus(orderId, Order.OrderStatus.PAYMENT_PROCESSING);
            var paymentResponse = paymentFeignClient.charge(
                    new PaymentFeignClient.PaymentRequest(
                            orderId,
                            command.customerId(),
                            order.getTotalAmount()
                    )
            );

            if (!paymentResponse.success()) {
                compensate(orderId, CompensateStage.INVENTORY_RESERVED);
                return SagaResult.failure(orderId, "Ödeme başarısız: " + paymentResponse.message());
            }

            // Adım 4: Siparişi onayla
            log.info("[SAGA] Adım 4: Sipariş onaylanıyor");
            orderService.updateStatus(orderId, Order.OrderStatus.CONFIRMED);
            publishEvent(order, command);

            return SagaResult.success(orderId, paymentResponse.transactionId());

        } catch (Exception ex) {
            log.error("[SAGA] Hata: {}", ex.getMessage(), ex);
            if (orderId != null) {
                compensate(orderId, CompensateStage.INVENTORY_RESERVED);
            }
            throw ex;
        }
    }

    private void compensate(String orderId, CompensateStage stage) {
        log.warn("[SAGA][COMPENSATE] Geri alma başlıyor - stage={}", stage);
        if (stage == CompensateStage.INVENTORY_RESERVED) {
            try {
                inventoryFeignClient.release(
                        new InventoryFeignClient.ReleaseRequest(orderId)
                );
            } catch (Exception ex) {
                log.error("[SAGA][COMPENSATE] Stok geri bırakma hatası", ex);
            }
            orderService.updateStatus(orderId, Order.OrderStatus.PAYMENT_FAILED);
        } else {
            orderService.updateStatus(orderId, Order.OrderStatus.CANCELLED);
        }
    }

    private void publishEvent(Order order, SagaCommand command) {
        var event = new OrderCreatedEvent(
                order.getId(),
                order.getCustomerId(),
                command.items().stream()
                        .map(i -> new OrderCreatedEvent.OrderItemEvent(
                                i.productId(), i.quantity(), i.price()))
                        .toList(),
                order.getTotalAmount()
        );
        kafkaTemplate.send("order-events", order.getId(), event);
        log.info("[KAFKA] OrderCreatedEvent yayınlandı - orderId={}", order.getId());
    }

    public SagaResult sagaFallback(SagaCommand command, Throwable ex) {
        log.error("[SAGA][FALLBACK] Circuit breaker açık: {}", ex.getMessage());
        return SagaResult.failure(null, "Sistem şu anda kullanılamıyor.");
    }

    public record SagaCommand(String customerId, List<SagaItem> items) {}

    public record SagaItem(String productId, Integer quantity, BigDecimal price) {}

    public record SagaResult(
            boolean success,
            String orderId,
            String transactionId,
            String message
    ) {
        static SagaResult success(String id, String txId) {
            return new SagaResult(true, id, txId, "Sipariş başarıyla oluşturuldu");
        }
        static SagaResult failure(String id, String msg) {
            return new SagaResult(false, id, null, msg);
        }
    }

    enum CompensateStage {
        ORDER_CREATED,
        INVENTORY_RESERVED
    }
}