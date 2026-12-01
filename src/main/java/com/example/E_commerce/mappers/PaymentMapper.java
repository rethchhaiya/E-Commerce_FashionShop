package com.example.E_commerce.mappers;

import org.springframework.stereotype.Component;

import com.example.E_commerce.dto.responses.PaymentResponse;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.Payment;

@Component
public class PaymentMapper {

    public PaymentResponse toResponse(Payment payment){
        Order order = payment.getOrder();

        return new PaymentResponse(
            payment.getId(),
            order == null ? null : order.getId(),
            payment.getMethod(),
            payment.getAmount(),
            payment.getStatus(),
            payment.getTransectionRef(),
            payment.getPaidAt(),
            payment.getPaywayTranId(),
            payment.getPaywayApv(),
            payment.getPaywayStatus()
        );
    }
}
