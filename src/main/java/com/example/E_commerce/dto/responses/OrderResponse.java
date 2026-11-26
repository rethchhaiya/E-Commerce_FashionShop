package com.example.E_commerce.dto.responses;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.example.E_commerce.models.OrderStatus;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {

    private Long id;
    private Long customerId;
    private OrderCustomerResponse customer;
    private Long shippingAddressId;
    private String shippingRecipientName;
    private String shippingPhone;
    private String shippingAddressLine;
    private String shippingCity;
    private String shippingProvince;
    private OrderStatus status;
    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal total;
    private List<OrderItemSummaryResponse> items;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
