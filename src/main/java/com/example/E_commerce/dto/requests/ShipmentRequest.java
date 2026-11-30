package com.example.E_commerce.dto.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ShipmentRequest {

    @NotNull
    private Long orderId;

    @NotBlank
    @Size(max = 100)
    private String carrier;

    @NotBlank
    @Size(max = 255)
    private String trackingNumber;
}
