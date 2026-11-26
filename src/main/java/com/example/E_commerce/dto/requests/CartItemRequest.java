package com.example.E_commerce.dto.requests;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CartItemRequest {

    @NotNull
    private Long cartId;

    @NotNull
    private Long variantId;

    @NotNull
    @Min(1)
    private Integer quantity;
}
