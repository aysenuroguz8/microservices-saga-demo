package com.demo.order.controller;

import com.demo.order.dto.OrderDtos.CreateOrderRequest;
import com.demo.order.dto.OrderDtos.OrderResponse;
import com.demo.order.entity.Order;
import com.demo.order.saga.OrderSagaOrchestrator;
import com.demo.order.saga.OrderSagaOrchestrator.SagaCommand;
import com.demo.order.saga.OrderSagaOrchestrator.SagaItem;
import com.demo.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderSagaOrchestrator sagaOrchestrator;
    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@RequestBody CreateOrderRequest request) {
        List<SagaItem> items = request.getItems().stream()
                .map(i -> new SagaItem(i.getProductId(), i.getQuantity(), i.getPrice()))
                .toList();

        var result = sagaOrchestrator.processOrder(
                new SagaCommand(request.getCustomerId(), items)
        );

        OrderResponse response = new OrderResponse();
        response.setOrderId(result.orderId());
        response.setCustomerId(request.getCustomerId());
        response.setStatus(result.success() ? "CONFIRMED" : "FAILED");
        response.setMessage(result.message());

        if (result.success()) {
            response.setTotalAmount(
                    orderService.findById(result.orderId()).getTotalAmount()
            );
            return ResponseEntity.ok(response);
        }
        return ResponseEntity.badRequest().body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable String id) {
        Order order = orderService.findById(id);
        OrderResponse response = new OrderResponse();
        response.setOrderId(order.getId());
        response.setCustomerId(order.getCustomerId());
        response.setStatus(order.getStatus().name());
        response.setTotalAmount(order.getTotalAmount());
        return ResponseEntity.ok(response);
    }
}