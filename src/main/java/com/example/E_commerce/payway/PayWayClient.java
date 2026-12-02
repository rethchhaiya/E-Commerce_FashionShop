package com.example.E_commerce.payway;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import com.example.E_commerce.exception.PayWayException;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.payway.dto.PayWayCheckTransactionResponse;
import com.example.E_commerce.payway.dto.PayWayGenerateQrResponse;

@Component
public class PayWayClient {

    private static final DateTimeFormatter REQ_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private static final List<String> CHECKOUT_HASH_FIELDS = List.of(
        "req_time", "merchant_id", "tran_id", "amount", "items", "shipping",
        "firstname", "lastname", "email", "phone", "type", "payment_option",
        "currency", "return_params", "lifetime");

    private static final List<String> QR_HASH_FIELDS = List.of(
        "req_time", "merchant_id", "tran_id", "amount", "items", "first_name",
        "last_name", "email", "phone", "purchase_type", "payment_option",
        "callback_url", "return_deeplink", "currency", "custom_fields",
        "return_params", "payout", "lifetime", "qr_image_template");

    private static final String QR_PAYMENT_OPTION = "abapay_khqr";

    private final PayWayProperties properties;
    private final RestClient restClient;

    public PayWayClient(PayWayProperties properties){
        this.properties = properties;
        this.restClient = RestClient.builder()
                                    .baseUrl(stripTrailingSlash(properties.getBaseUrl()))
                                    .build();
    }

    public Map<String,String> buildCheckoutForm(String tranId, BigDecimal amount, Customer customer, Long paymentId){
        Map<String,String> fields = new LinkedHashMap<>();
        fields.put("req_time", utcNow());
        fields.put("merchant_id", properties.getMerchantId());
        fields.put("tran_id", tranId);
        fields.put("amount", amount.setScale(2, RoundingMode.HALF_UP).toPlainString());
        fields.put("type", "purchase");
        fields.put("payment_option", "");
        fields.put("currency", properties.getCurrency());
        fields.put("return_params", String.valueOf(paymentId));
        fields.put("lifetime", String.valueOf(properties.getLifetimeMinutes()));

        putIfHasText(fields, "firstname", sanitizeName(customer.getUserName()));
        putIfHasText(fields, "email", sanitizeEmail(customer.getEmail()));
        putIfHasText(fields, "phone", sanitizePhone(customer.getPhone()));

        fields.put("hash", hash(concatenate(fields, CHECKOUT_HASH_FIELDS)));
        fields.put("view_type", "");
        fields.put("payment_gate", "0");

        return fields;
    }

    public Map<String, Object> buildQrRequest(String tranId, BigDecimal amount, Customer customer, Long paymentId){
        String[] name = splitName(customer == null ? null : customer.getUserName());
        String callbackUrl = encodeCallbackUrl(qrCallbackUrl(paymentId));
        int lifetime = Math.max(3, properties.getLifetimeMinutes());

        Map<String,Object> fields = new LinkedHashMap<>();
        fields.put("req_time", utcNow());
        fields.put("merchant_id", properties.getMerchantId());
        fields.put("tran_id", tranId);
        fields.put("amount", formatAmount(amount));
        putIfHasTextValue(fields, "first_name", name[0]);
        putIfHasTextValue(fields, "last_name", name[1]);
        putIfHasTextValue(fields, "email", customer == null ? null : sanitizeEmail(customer.getEmail()));
        putIfHasTextValue(fields, "phone", customer == null ? null : sanitizePhone(customer.getPhone()));
        fields.put("purchase_type", "purchase");
        fields.put("payment_option", QR_PAYMENT_OPTION);
        putIfHasTextValue(fields, "callback_url", callbackUrl);
        fields.put("currency", properties.getCurrency());
        putIfHasTextValue(fields, "return_params", String.valueOf(paymentId));
        fields.put("lifetime", lifetime);
        fields.put("qr_image_template", properties.getQrImageTemplate());
        fields.put("hash", hash(concatenate(fields, QR_HASH_FIELDS)));

        return fields;
    }

    public String purchaseUrl(){
        return stripTrailingSlash(properties.getBaseUrl()) + "/api/payment-gateway/v1/payments/purchase";
    }

    public PayWayGenerateQrResponse generateQr(Map<String,Object> body){
        try {
            PayWayGenerateQrResponse response = restClient.post()
                .uri("/api/payment-gateway/v1/payments/generate-qr")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(PayWayGenerateQrResponse.class);

            if(response == null){
                throw new PayWayException("PayWay returned an empty response");
            }

            String code = response.status() == null ? null : response.status().code();

            if(!"0".equals(code)){
                String message = response.status() == null ? "unknown error" : response.status().message();
                throw new PayWayException("PayWay QR generation failed: " + message + " (code " + code + ")");
            }

            return response;
        } catch(PayWayException exception){
            throw exception;
        } catch(Exception exception){
            throw new PayWayException("PayWay request failed: " + exception.getMessage(), exception);
        }
    }

    public String scriptUrl(){
        return properties.getScriptUrl();
    }

    public PayWayCheckTransactionResponse checkTransaction(String tranId){
        String reqTime = utcNow();

        Map<String,String> body = new LinkedHashMap<>();
        body.put("req_time", reqTime);
        body.put("merchant_id", properties.getMerchantId());
        body.put("tran_id", tranId);
        body.put("hash", hash(reqTime + properties.getMerchantId() + tranId));

        try {
            PayWayCheckTransactionResponse response = restClient.post()
                .uri("/api/payment-gateway/v1/payments/check-transaction-2")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(PayWayCheckTransactionResponse.class);

            if(response == null){
                throw new PayWayException("PayWay returned an empty response");
            }

            return response;
        } catch(PayWayException exception){
            throw exception;
        } catch(Exception exception){
            throw new PayWayException("PayWay request failed: " + exception.getMessage(), exception);
        }
    }

    String hash(String data){
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(properties.getApiKey().getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            return Base64.getEncoder().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch(Exception exception){
            throw new PayWayException("Could not sign PayWay request", exception);
        }
    }

    private static String concatenate(Map<String,?> fields, List<String> keys){
        StringBuilder builder = new StringBuilder();
        for(String key : keys){
            Object value = fields.get(key);
            builder.append(value == null ? "" : value);
        }
        return builder.toString();
    }

    private static String utcNow(){
        return LocalDateTime.now(ZoneOffset.UTC).format(REQ_TIME_FORMAT);
    }

    private static void putIfHasText(Map<String,String> fields, String key, String value){
        if(StringUtils.hasText(value)){
            fields.put(key, value);
        }
    }

    private static void putIfHasTextValue(Map<String,Object> fields, String key, String value){
        if(StringUtils.hasText(value)){
            fields.put(key, value);
        }
    }

    private String formatAmount(BigDecimal amount){
        if("KHR".equalsIgnoreCase(properties.getCurrency())){
            return amount.setScale(0, RoundingMode.HALF_UP).toPlainString();
        }

        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String[] splitName(String value){
        if(!StringUtils.hasText(value)){
            return new String[]{null, null};
        }

        String cleaned = value.replaceAll("[^A-Za-z ]", " ").trim().replaceAll("\\s+", " ");

        if(cleaned.isEmpty()){
            return new String[]{null, null};
        }

        int separator = cleaned.indexOf(' ');
        String first = separator < 0 ? cleaned : cleaned.substring(0, separator);
        String last = separator < 0 ? null : cleaned.substring(separator + 1);

        return new String[]{truncate(first, 20), truncate(last, 20)};
    }

    private static String truncate(String value, int maxLength){
        if(value == null){
            return null;
        }

        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    private String qrCallbackUrl(Long paymentId){
        String base = stripTrailingSlash(properties.getQrCallbackUrl());

        if(!StringUtils.hasText(base)){
            base = deriveQrCallbackUrl(properties.getReturnUrl());
        }

        if(!StringUtils.hasText(base) || paymentId == null){
            return null;
        }

        return base + (base.contains("?") ? "&" : "?") + "paymentId=" + paymentId;
    }

    private static String deriveQrCallbackUrl(String returnUrl){
        if(!StringUtils.hasText(returnUrl)){
            return null;
        }

        String base = stripTrailingSlash(returnUrl);

        if(base.endsWith("/callback")){
            return base.substring(0, base.length() - "/callback".length()) + "/qr/callback";
        }

        return base + "/qr/callback";
    }

    private static String encodeCallbackUrl(String callbackUrl){
        if(!StringUtils.hasText(callbackUrl)){
            return null;
        }

        return Base64.getEncoder().encodeToString(callbackUrl.getBytes(StandardCharsets.UTF_8));
    }

    private static String sanitizeName(String value){
        if(!StringUtils.hasText(value)){
            return null;
        }

        String cleaned = value.replaceAll("[^A-Za-z ]", "").trim();

        if(cleaned.isEmpty()){
            return null;
        }

        return cleaned.length() > 100 ? cleaned.substring(0, 100) : cleaned;
    }

    private static String sanitizeEmail(String value){
        if(!StringUtils.hasText(value)){
            return null;
        }

        String cleaned = value.trim();

        if(cleaned.length() > 50 || !cleaned.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")){
            return null;
        }

        return cleaned;
    }

    private static String sanitizePhone(String value){
        if(!StringUtils.hasText(value)){
            return null;
        }

        String cleaned = value.replaceAll("[^0-9+]", "").trim();

        if(cleaned.isEmpty() || cleaned.length() > 20){
            return null;
        }

        return cleaned;
    }

    private static String stripTrailingSlash(String value){
        if(value == null){
            return "";
        }

        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
