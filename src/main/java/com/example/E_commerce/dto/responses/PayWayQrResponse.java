package com.example.E_commerce.dto.responses;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PayWayQrResponse {

    private Long paymentId;
    private String tranId;
    private BigDecimal amount;
    private String currency;
    private String qrString;
    private String qrImage;
    private String abapayDeeplink;
    private String appStore;
    private String playStore;
    private LocalDateTime expiresAt;
}
