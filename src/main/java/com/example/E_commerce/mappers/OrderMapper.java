package com.example.E_commerce.mappers;

import java.util.List;

import org.springframework.stereotype.Component;

import com.example.E_commerce.dto.responses.OrderCustomerResponse;
import com.example.E_commerce.dto.responses.OrderItemSummaryResponse;
import com.example.E_commerce.dto.responses.OrderResponse;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Order;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order){
        return toResponse(order, List.of());
    }

    public OrderResponse toResponse(Order order, List<OrderItemSummaryResponse> items){
        Customer customer = order.getCustomer();

        return new OrderResponse(
            order.getId(),
            customer == null ? null : customer.getId(),
            toCustomerResponse(customer),
            order.getShippingAddressId(),
            order.getShippingRecipientName(),
            order.getShippingPhone(),
            order.getShippingAddressLine(),
            order.getShippingCity(),
            order.getShippingProvince(),
            order.getStatus(),
            order.getSubtotal(),
            order.getDiscount(),
            order.getTotal(),
            items == null ? List.of() : items,
            order.getCreatedAt(),
            order.getUpdatedAt()
        );
    }

    private OrderCustomerResponse toCustomerResponse(Customer customer){
        if(customer == null){
            return null;
        }

        return new OrderCustomerResponse(
            customer.getId(),
            customer.getUserName(),
            customer.getEmail()
        );
    }
}
