package com.demo.inventory.controller;

import com.demo.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping("/reserve")
    public ResponseEntity<ReserveResponse> reserve(@RequestBody ReserveRequest request) {
        var items = request.items().stream()
                .map(i -> new InventoryService.ItemRequest(i.productId(), i.quantity()))
                .toList();
        var result = inventoryService.reserve(request.orderId(), items);
        return ResponseEntity.ok(new ReserveResponse(result.success(), result.message()));
    }

    @PostMapping("/release")
    public ResponseEntity<Void> release(@RequestBody ReleaseRequest request) {
        inventoryService.release(request.orderId());
        return ResponseEntity.ok().build();
    }

    record ReserveRequest(String orderId, List<ItemDto> items) {}
    record ItemDto(String productId, Integer quantity) {}
    record ReserveResponse(boolean success, String message) {}
    record ReleaseRequest(String orderId) {}
}