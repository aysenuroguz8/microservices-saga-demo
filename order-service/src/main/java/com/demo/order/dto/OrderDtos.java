package com.demo.order.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

public class OrderDtos {

    @Data
    public static class CreateOrderRequest {
        private String customerId;
        private List<OrderItemRequest> items;
    }

    @Data
    public static class OrderItemRequest {
        private String productId;
        private Integer quantity;
        private BigDecimal price;
    }

    @Data
    public static class OrderResponse {
        private String orderId;
        private String customerId;
        private String status;
        private BigDecimal totalAmount;
        private String message;
    }
}