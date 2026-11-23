package com.example.E_commerce.mappers;

import org.springframework.stereotype.Component;

import com.example.E_commerce.dto.responses.OrderResponse;
import com.example.E_commerce.models.Order;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order){
        return new OrderResponse(
            order.getId(),
            order.getCustomerId(),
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
            order.getCreatedAt(),
            order.getUpdatedAt()
        );
    }
}
