package com.example.E_commerce.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.E_commerce.dto.responses.PaymentResponse;
import com.example.E_commerce.exception.InvalidPaymentAmountException;
import com.example.E_commerce.mappers.PaymentMapper;
import com.example.E_commerce.models.Customer;
import com.example.E_commerce.models.Order;
import com.example.E_commerce.models.Payment;
import com.example.E_commerce.models.PaymentMethod;
import com.example.E_commerce.models.PaymentStatus;
import com.example.E_commerce.payway.PayWayClient;
import com.example.E_commerce.payway.PayWayProperties;
import com.example.E_commerce.payway.dto.PayWayCheckTransactionResponse;
import com.example.E_commerce.repository.OrderRepository;
import com.example.E_commerce.repository.PaymentRepository;

@ExtendWith(MockitoExtension.class)
class PayWayServiceTest {

    @Mock
    private PayWayClient client;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private PaymentService paymentService;

    private PayWayService payWayService;

    private Customer customer;
    private Order order;
    private Payment payment;

    @BeforeEach
    void setUp(){
        PayWayProperties properties = new PayWayProperties();
        properties.setMerchantId("ec000002");
        properties.setApiKey("secret");

        payWayService = new PayWayService(properties, client, paymentRepository, orderRepository, paymentService,
                                          new PaymentMapper());

        customer = new Customer();
        customer.setId(1L);

        order = new Order();
        order.setId(1L);
        order.setCustomer(customer);
        order.setTotal(new BigDecimal("49.98"));

        payment = new Payment();
        payment.setId(10L);
        payment.setOrder(order);
        payment.setMethod(PaymentMethod.payway);
        payment.setAmount(new BigDecimal("49.98"));
        payment.setStatus(PaymentStatus.pending);
        payment.setPaywayTranId("PW123");
    }

    @Test
    void verifyMarksPaymentPaidWhenApproved(){
        when(paymentService.requireAccessiblePayment(10L)).thenReturn(payment);
        when(client.checkTransaction("PW123"))
            .thenReturn(response("00", 0, "APPROVED", new BigDecimal("49.98"), "123456"));
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
        when(paymentService.applyStatus(any(), any(), any(), any(), any())).thenReturn(new PaymentResponse());

        payWayService.verify(10L);

        verify(paymentService).applyStatus(eq(payment), eq(order), eq(PaymentStatus.paid), eq("123456"), eq(1L));
        assertThat(payment.getPaywayApv()).isEqualTo("123456");
        assertThat(payment.getPaywayStatus()).isEqualTo("APPROVED");
    }

    @Test
    void verifyKeepsPaymentPendingWhenPayWayIsPending(){
        when(paymentService.requireAccessiblePayment(10L)).thenReturn(payment);
        when(client.checkTransaction("PW123"))
            .thenReturn(response("00", 2, "PENDING", new BigDecimal("49.98"), ""));

        payWayService.verify(10L);

        verify(paymentService, never()).applyStatus(any(), any(), any(), any(), any());
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.pending);
    }

    @Test
    void verifyMarksPaymentFailedWhenDeclined(){
        when(paymentService.requireAccessiblePayment(10L)).thenReturn(payment);
        when(client.checkTransaction("PW123"))
            .thenReturn(response("00", 3, "DECLINED", new BigDecimal("49.98"), ""));
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
        when(paymentService.applyStatus(any(), any(), any(), any(), any())).thenReturn(new PaymentResponse());

        payWayService.verify(10L);

        verify(paymentService).applyStatus(eq(payment), eq(order), eq(PaymentStatus.failed), eq("PW123"), eq(1L));
    }

    @Test
    void verifyMarksPaymentRefundedWhenRefunded(){
        payment.setStatus(PaymentStatus.paid);
        when(paymentService.requireAccessiblePayment(10L)).thenReturn(payment);
        when(client.checkTransaction("PW123"))
            .thenReturn(response("00", 4, "REFUNDED", new BigDecimal("49.98"), "123456"));
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
        when(paymentService.applyStatus(any(), any(), any(), any(), any())).thenReturn(new PaymentResponse());

        payWayService.verify(10L);

        verify(paymentService).applyStatus(eq(payment), eq(order), eq(PaymentStatus.refunded), eq("123456"), eq(1L));
    }

    @Test
    void verifyRejectsApprovedAmountThatDoesNotMatch(){
        when(paymentService.requireAccessiblePayment(10L)).thenReturn(payment);
        when(client.checkTransaction("PW123"))
            .thenReturn(response("00", 0, "APPROVED", new BigDecimal("40.00"), "123456"));

        assertThatThrownBy(() -> payWayService.verify(10L))
            .isInstanceOf(InvalidPaymentAmountException.class)
            .hasMessageContaining("does not match");

        verify(paymentService, never()).applyStatus(any(), any(), any(), any(), any());
    }

    @Test
    void verifyTreatsUnknownTransactionAsPending(){
        when(paymentService.requireAccessiblePayment(10L)).thenReturn(payment);
        when(client.checkTransaction("PW123"))
            .thenReturn(new PayWayCheckTransactionResponse(
                null, new PayWayCheckTransactionResponse.PayWayStatus("6", "Transaction not found", "PW123")));

        payWayService.verify(10L);

        verify(paymentService, never()).applyStatus(any(), any(), any(), any(), any());
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.pending);
    }

    private PayWayCheckTransactionResponse response(String code, int statusCode, String status, BigDecimal total, String apv){
        return new PayWayCheckTransactionResponse(
            new PayWayCheckTransactionResponse.PayWayTransactionData(
                statusCode, total, total, total, "USD", status, apv, "2026-01-01 00:00:00"),
            new PayWayCheckTransactionResponse.PayWayStatus(code, "Success", "PW123"));
    }
}
