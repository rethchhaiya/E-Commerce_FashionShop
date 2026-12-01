package com.example.E_commerce.payway;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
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

    private PayWayClient client(String apiKey){
        PayWayProperties properties = new PayWayProperties();
        properties.setMerchantId("ec000002");
        properties.setApiKey(apiKey);
        properties.setCurrency("USD");
        properties.setLifetimeMinutes(15);

        return new PayWayClient(properties);
    }
}
