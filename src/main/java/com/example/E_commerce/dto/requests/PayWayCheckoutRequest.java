package com.example.E_commerce.dto.requests;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class PayWayCheckoutRequest {

    @NotNull
    private Long orderId;
}
