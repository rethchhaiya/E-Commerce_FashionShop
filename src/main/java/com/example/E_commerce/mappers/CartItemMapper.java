package com.example.E_commerce.mappers;

import org.springframework.stereotype.Component;

import com.example.E_commerce.dto.responses.CartItemResponse;
import com.example.E_commerce.models.Cart;
import com.example.E_commerce.models.CartItem;

@Component
public class CartItemMapper {

    public CartItemResponse toResponse(CartItem item){
        Cart cart = item.getCart();

        return new CartItemResponse(
            item.getId(),
            cart == null ? null : cart.getId(),
            item.getVariantId(),
            item.getQuantity(),
            item.getAddedAt()
        );
    }
}
