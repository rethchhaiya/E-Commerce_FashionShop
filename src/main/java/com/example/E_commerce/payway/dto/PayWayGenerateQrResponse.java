package com.example.E_commerce.payway.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PayWayGenerateQrResponse(
    @JsonProperty("status") PayWayStatus status,
    @JsonProperty("amount") BigDecimal amount,
    @JsonProperty("currency") String currency,
    @JsonProperty("qrString") String qrString,
    @JsonProperty("qrImage") String qrImage,
    @JsonProperty("abapay_deeplink") String abapayDeeplink,
    @JsonProperty("app_store") String appStore,
    @JsonProperty("play_store") String playStore
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PayWayStatus(
        @JsonProperty("code") String code,
        @JsonProperty("message") String message,
        @JsonProperty("trace_id") String traceId
    ) {
    }
}
