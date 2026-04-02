package com.demo.order.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.List;

@FeignClient(
        name = "inventory-service",
        url = "${inventory.service.url}",
        fallback = InventoryFeignClient.InventoryFallback.class
)
public interface InventoryFeignClient {

    @PostMapping("/api/inventory/reserve")
    ReserveResponse reserve(@RequestBody ReserveRequest request);

    @PostMapping("/api/inventory/release")
    void release(@RequestBody ReleaseRequest request);

    record ReserveRequest(String orderId, List<ItemRequest> items) {}
    record ItemRequest(String productId, Integer quantity) {}
    record ReserveResponse(boolean success, String message) {}
    record ReleaseRequest(String orderId) {}

    class InventoryFallback implements InventoryFeignClient {
        @Override
        public ReserveResponse reserve(ReserveRequest request) {
            return new ReserveResponse(false, "Inventory service unavailable");
        }
        @Override
        public void release(ReleaseRequest request) {}
    }
}