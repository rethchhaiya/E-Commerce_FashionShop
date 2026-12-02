package com.example.E_commerce.dto.requests;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonAlias;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class PayWayQrCallbackRequest {

    @JsonAlias({"transaction_id", "transactionId"})
    private String transactionId;

    @JsonAlias({"merchant_ref", "merchantRef"})
    private String merchantRef;

    @JsonAlias({"payment_status_code", "paymentStatusCode"})
    private Integer paymentStatusCode;

    @JsonAlias({"payment_status", "paymentStatus"})
    private String paymentStatus;

    @JsonAlias({"original_amount", "originalAmount"})
    private BigDecimal originalAmount;

    @JsonAlias({"original_currency", "originalCurrency"})
    private String originalCurrency;

    @JsonAlias({"payment_amount", "paymentAmount"})
    private BigDecimal paymentAmount;

    @JsonAlias({"payment_currency", "paymentCurrency"})
    private String paymentCurrency;

    private String apv;

    @JsonAlias({"return_params", "returnParams"})
    private String returnParams;
}
