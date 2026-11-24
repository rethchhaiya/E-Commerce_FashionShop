package com.example.E_commerce.mappers;

import org.springframework.stereotype.Component;

import com.example.E_commerce.dto.responses.OrderItemResponse;
import com.example.E_commerce.models.OrderItem;

@Component
public class OrderItemMapper {

    public OrderItemResponse toResponse(OrderItem item){
        return new OrderItemResponse(
            item.getId(),
            item.getOrderId(),
            item.getVariantId(),
            item.getQuantity(),
            item.getUnitPrice(),
            item.getUnitCost()
        );
    }
}
