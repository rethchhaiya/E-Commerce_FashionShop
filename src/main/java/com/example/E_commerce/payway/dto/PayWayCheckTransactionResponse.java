package com.example.E_commerce.payway.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PayWayCheckTransactionResponse(
    @JsonProperty("data") PayWayTransactionData data,
    @JsonProperty("status") PayWayStatus status
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PayWayTransactionData(
        @JsonProperty("payment_status_code") Integer paymentStatusCode,
        @JsonProperty("total_amount") BigDecimal totalAmount,
        @JsonProperty("original_amount") BigDecimal originalAmount,
        @JsonProperty("payment_amount") BigDecimal paymentAmount,
        @JsonProperty("payment_currency") String paymentCurrency,
        @JsonProperty("payment_status") String paymentStatus,
        @JsonProperty("apv") String apv,
        @JsonProperty("transaction_date") String transactionDate
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PayWayStatus(
        @JsonProperty("code") String code,
        @JsonProperty("message") String message,
        @JsonProperty("tran_id") String tranId
    ) {
    }
}
