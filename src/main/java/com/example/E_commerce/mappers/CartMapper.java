package com.example.E_commerce.mappers;

import org.springframework.stereotype.Component;

import com.example.E_commerce.dto.responses.CartResponse;
import com.example.E_commerce.models.Cart;
import com.example.E_commerce.models.Customer;

@Component
public class CartMapper {

    public CartResponse toResponse(Cart cart){
        Customer customer = cart.getCustomer();

        return new CartResponse(
            cart.getId(),
            customer == null ? null : customer.getId(),
            cart.getCreatedAt(),
            cart.getConvertedOrderId()
        );
    }
}
