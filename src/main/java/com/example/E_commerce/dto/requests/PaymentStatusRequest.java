package com.example.E_commerce.dto.requests;

import com.example.E_commerce.models.PaymentStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class PaymentStatusRequest {

    @NotNull
    private PaymentStatus status;

    @Size(max = 255)
    private String transectionRef;
}
