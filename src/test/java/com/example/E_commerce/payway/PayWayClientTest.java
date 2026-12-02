package com.example.E_commerce.payway;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.example.E_commerce.models.Customer;

class PayWayClientTest {

    @Test
    void hashMatchesKnownHmacSha512Vector(){
        PayWayClient client = client("secret");

        assertThat(client.hash("hello"))
            .isEqualTo("2xWVroimL9FR7By6gbmMOd+C2q57TLmCD0RtW/AvHc/KZoPYjKs+Jz9ZY6uOxGmnRrWxkIY3Ejn2fR5fmaeUQA==");
    }

    @Test
    void checkoutFormContainsSignedFields(){
        PayWayClient client = client("secret");
        Customer customer = new Customer();
        customer.setUserName("Reth Chhaiya");
        customer.setEmail("reth@example.com");
        customer.setPhone("012345678");

        Map<String,String> fields = client.buildCheckoutForm("PW123", new BigDecimal("49.98"), customer, 10L);

        assertThat(fields)
            .containsEntry("merchant_id", "ec000002")
            .containsEntry("tran_id", "PW123")
            .containsEntry("amount", "49.98")
            .containsEntry("currency", "USD")
            .containsEntry("return_params", "10")
            .containsEntry("payment_gate", "0")
            .containsEntry("firstname", "Reth Chhaiya")
            .containsEntry("email", "reth@example.com")
            .containsEntry("phone", "012345678")
            .containsKey("hash");

        assertThat(fields.get("hash")).isNotBlank();
    }

    @Test
    void hashChangesWhenAmountChanges(){
        PayWayClient client = client("secret");
        Customer customer = new Customer();
        customer.setUserName("Reth");

        Map<String,String> first = client.buildCheckoutForm("PW1", new BigDecimal("10.00"), customer, 1L);
        Map<String,String> second = client.buildCheckoutForm("PW1", new BigDecimal("20.00"), customer, 1L);

        assertThat(first.get("hash")).isNotEqualTo(second.get("hash"));
    }

    @Test
    void invalidBuyerValuesAreDropped(){
        PayWayClient client = client("secret");
        Customer customer = new Customer();
        customer.setUserName("12345");
        customer.setEmail("not-an-email");
        customer.setPhone("abc");

        Map<String,String> fields = client.buildCheckoutForm("PW1", new BigDecimal("10.00"), customer, 1L);

        assertThat(fields).doesNotContainKeys("firstname", "email", "phone");
    }

    @Test
    void qrRequestContainsSignedFields(){
        PayWayClient client = client("secret", "https://shop.example.com/api/payway/callback");
        Customer customer = new Customer();
        customer.setUserName("Reth Chhaiya");
        customer.setEmail("reth@example.com");
        customer.setPhone("012345678");

        Map<String,Object> fields = client.buildQrRequest("VR123", new BigDecimal("49.98"), customer, 10L);

        assertThat(fields)
            .containsEntry("merchant_id", "ec000002")
            .containsEntry("tran_id", "VR123")
            .containsEntry("amount", "49.98")
            .containsEntry("currency", "USD")
            .containsEntry("purchase_type", "purchase")
            .containsEntry("payment_option", "abapay_khqr")
            .containsEntry("first_name", "Reth")
            .containsEntry("last_name", "Chhaiya")
            .containsEntry("email", "reth@example.com")
            .containsEntry("phone", "012345678")
            .containsEntry("return_params", "10")
            .containsEntry("lifetime", 15)
            .containsEntry("qr_image_template", "template3_color")
            .containsKey("hash");

        assertThat((String) fields.get("hash")).isNotBlank();
        assertThat((String) fields.get("req_time")).hasSize(14);
    }

    @Test
    void qrCallbackUrlIsBase64EncodedWithPaymentId(){
        PayWayClient client = client("secret", "https://shop.example.com/api/payway/callback");
        Customer customer = new Customer();
        customer.setUserName("Reth");

        Map<String,Object> fields = client.buildQrRequest("VR123", new BigDecimal("10.00"), customer, 42L);
        String encoded = (String) fields.get("callback_url");
        String decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);

        assertThat(decoded)
            .isEqualTo("https://shop.example.com/api/payway/qr/callback?paymentId=42");
    }

    @Test
    void qrRequestOmitsCallbackUrlWhenReturnUrlMissing(){
        PayWayClient client = client("secret");

        Map<String,Object> fields = client.buildQrRequest("VR123", new BigDecimal("10.00"), new Customer(), 42L);

        assertThat(fields).doesNotContainKey("callback_url");
    }

    @Test
    void qrHashChangesWhenAmountChanges(){
        PayWayClient client = client("secret");
        Customer customer = new Customer();
        customer.setUserName("Reth");

        Map<String,Object> first = client.buildQrRequest("VR1", new BigDecimal("10.00"), customer, 1L);
        Map<String,Object> second = client.buildQrRequest("VR1", new BigDecimal("20.00"), customer, 1L);

        assertThat(first.get("hash")).isNotEqualTo(second.get("hash"));
    }

    @Test
    void qrLifetimeIsAtLeastThreeMinutes(){
        PayWayProperties properties = properties("secret");
        properties.setLifetimeMinutes(1);
        PayWayClient client = new PayWayClient(properties);

        Map<String,Object> fields = client.buildQrRequest("VR1", new BigDecimal("10.00"), new Customer(), 1L);

        assertThat(fields).containsEntry("lifetime", 3);
    }

    @Test
    void qrInvalidBuyerValuesAreDropped(){
        PayWayClient client = client("secret");
        Customer customer = new Customer();
        customer.setUserName("12345");
        customer.setEmail("not-an-email");
        customer.setPhone("abc");

        Map<String,Object> fields = client.buildQrRequest("VR1", new BigDecimal("10.00"), customer, 1L);

        assertThat(fields).doesNotContainKeys("first_name", "last_name", "email", "phone");
    }

    private PayWayClient client(String apiKey){
        return new PayWayClient(properties(apiKey));
    }

    private PayWayClient client(String apiKey, String returnUrl){
        PayWayProperties properties = properties(apiKey);
        properties.setReturnUrl(returnUrl);

        return new PayWayClient(properties);
    }

    private PayWayProperties properties(String apiKey){
        PayWayProperties properties = new PayWayProperties();
        properties.setMerchantId("ec000002");
        properties.setApiKey(apiKey);
        properties.setCurrency("USD");
        properties.setLifetimeMinutes(15);

        return properties;
    }
}
