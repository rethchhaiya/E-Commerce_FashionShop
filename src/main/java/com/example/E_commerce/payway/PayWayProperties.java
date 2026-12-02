package com.example.E_commerce.payway;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.payway")
public class PayWayProperties {

    private String baseUrl = "https://checkout-sandbox.payway.com.kh";
    private String merchantId = "";
    private String apiKey = "";
    private String currency = "USD";
    private String returnUrl = "";
    private String scriptUrl = "https://checkout.payway.com.kh/plugins/checkout2-0.js";
    private int lifetimeMinutes = 15;
    private String qrImageTemplate = "template3_color";
    private String qrCallbackUrl = "";
}
