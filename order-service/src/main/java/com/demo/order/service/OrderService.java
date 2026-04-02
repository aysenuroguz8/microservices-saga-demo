package com.demo.order.service;

import com.demo.order.entity.Order;
import com.demo.order.entity.OrderItem;
import com.demo.order.saga.OrderSagaOrchestrator.SagaCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Repository
interface OrderRepository extends JpaRepository<Order, String> {}

@Repository
interface OrderItemRepository extends JpaRepository<OrderItem, String> {}

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository itemRepository;

    @Transactional
    public Order create(SagaCommand command) {
        Order order = new Order();
        order.setCustomerId(command.customerId());

        BigDecimal total = command.items().stream()
                .map(i -> i.price().multiply(BigDecimal.valueOf(i.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setTotalAmount(total);

        Order saved = orderRepository.save(order);

        List<OrderItem> items = command.items().stream().map(i -> {
            OrderItem item = new OrderItem();
            item.setOrder(saved);
            item.setProductId(i.productId());
            item.setQuantity(i.quantity());
            item.setPrice(i.price());
            return item;
        }).collect(Collectors.toList());

        itemRepository.saveAll(items);
        saved.setItems(items);
        return saved;
    }

    @Transactional
    public void updateStatus(String orderId, Order.OrderStatus status) {
        orderRepository.findById(orderId).ifPresent(order -> {
            order.setStatus(status);
            orderRepository.save(order);
        });
    }

    public Order findById(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    }
}