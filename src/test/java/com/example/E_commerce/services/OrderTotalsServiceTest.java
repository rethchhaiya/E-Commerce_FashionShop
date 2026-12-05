package com.example.E_commerce.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.E_commerce.exception.InvalidDiscountException;
import com.example.E_commerce.exception.InvalidOrderRequestException;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.OrderItem;
import com.example.E_commerce.repository.OrderItemRepository;
import com.example.E_commerce.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class OrderTotalsServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    private OrderTotalsService orderTotalsService;

    @BeforeEach
    void setUp(){
        orderTotalsService = new OrderTotalsService(orderRepository, orderItemRepository);
    }

    @Test
    void recalculatesTotalsFromItems(){
        Order order = order(10L, "5.00");
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(10L)).thenReturn(List.of(
            item(101L, "19.99", 2),
            item(102L, "10.00", 1)
        ));
        when(orderRepository.save(order)).thenReturn(order);

        Order updated = orderTotalsService.recalculate(10L);

        assertThat(updated.getSubtotal()).isEqualByComparingTo("49.98");
        assertThat(updated.getTotal()).isEqualByComparingTo("44.98");
    }

    @Test
    void recalculatesToZeroWhenNoItemsRemain(){
        Order order = order(10L, "0.00");
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(10L)).thenReturn(List.of());
        when(orderRepository.save(order)).thenReturn(order);

        Order updated = orderTotalsService.recalculate(10L);

        assertThat(updated.getSubtotal()).isEqualByComparingTo("0.00");
        assertThat(updated.getTotal()).isEqualByComparingTo("0.00");
    }

    @Test
    void rejectsDiscountGreaterThanItemsSubtotal(){
        Order order = order(10L, "60.00");
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(10L)).thenReturn(List.of(item(101L, "19.99", 2)));

        assertThatThrownBy(() -> orderTotalsService.recalculate(10L))
            .isInstanceOf(InvalidDiscountException.class)
            .hasMessage("Discount cannot be greater than subtotal");
    }

    @Test
    void rejectsZeroTotalWhenSubtotalIsPositive(){
        Order order = order(10L, "49.98");
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByOrderId(10L)).thenReturn(List.of(item(101L, "24.99", 2)));

        assertThatThrownBy(() -> orderTotalsService.recalculate(10L))
            .isInstanceOf(InvalidOrderRequestException.class)
            .hasMessage("Order total must be greater than zero");
    }

    private Order order(Long id, String discount){
        Order order = new Order();
        order.setId(id);
        order.setDiscount(new BigDecimal(discount));
        return order;
    }

    private OrderItem item(Long id, String unitPrice, int quantity){
        OrderItem item = new OrderItem();
        item.setId(id);
        item.setOrderId(10L);
        item.setUnitPrice(new BigDecimal(unitPrice));
        item.setQuantity(quantity);
        return item;
    }
}
