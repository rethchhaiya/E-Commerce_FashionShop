package com.example.E_commerce.dto.responses;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.example.E_commerce.models.PaymentMethod;
import com.example.E_commerce.models.PaymentStatus;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {

    private Long id;
    private Long orderId;
    private PaymentMethod method;
    private BigDecimal amount;
    private PaymentStatus status;
    private String transectionRef;
    private LocalDateTime paidAt;
    private String paywayTranId;
    private String paywayApv;
    private String paywayStatus;
}
