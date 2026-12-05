package com.example.E_commerce.services;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.E_commerce.exception.InvalidDiscountException;
import com.example.E_commerce.exception.InvalidOrderRequestException;
import com.example.E_commerce.exception.ResourceNotFoundException;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.OrderItem;
import com.example.E_commerce.repository.OrderItemRepository;
import com.example.E_commerce.repository.OrderRepository;

@Service
public class OrderTotalsService {

    private static final BigDecimal MAX_SUBTOTAL = new BigDecimal("9999999999.99");

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public OrderTotalsService(OrderRepository orderRepository, OrderItemRepository orderItemRepository){
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @Transactional
    public Order recalculate(Long orderId){
        Order order = orderRepository.findById(orderId)
                                     .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        return recalculate(order);
    }

    public Order recalculate(Order order){
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        BigDecimal subtotal = items.stream()
                                   .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                                   .reduce(BigDecimal.ZERO, BigDecimal::add);

        if(subtotal.compareTo(MAX_SUBTOTAL) > 0){
            throw new InvalidOrderRequestException("Order subtotal exceeds the maximum allowed value");
        }

        BigDecimal discount = order.getDiscount() == null ? BigDecimal.ZERO : order.getDiscount();

        if(discount.compareTo(subtotal) > 0){
            throw new InvalidDiscountException("Discount cannot be greater than subtotal");
        }

        BigDecimal total = subtotal.subtract(discount);

        if(subtotal.compareTo(BigDecimal.ZERO) > 0 && total.compareTo(BigDecimal.ZERO) <= 0){
            throw new InvalidOrderRequestException("Order total must be greater than zero");
        }

        order.setSubtotal(subtotal);
        order.setTotal(total);
        order.setUpdatedAt(LocalDateTime.now());

        return orderRepository.save(order);
    }
}
