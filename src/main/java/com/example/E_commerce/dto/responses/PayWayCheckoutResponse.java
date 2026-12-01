package com.example.E_commerce.dto.responses;

import java.math.BigDecimal;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PayWayCheckoutResponse {

    private Long paymentId;
    private String tranId;
    private BigDecimal amount;
    private String currency;
    private String method;
    private String actionUrl;
    private String scriptUrl;
    private String callbackUrl;
    private Map<String,String> formFields;
}
