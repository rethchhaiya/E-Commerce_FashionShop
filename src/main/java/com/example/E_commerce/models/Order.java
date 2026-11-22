package com.example.E_commerce.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Entity
@NoArgsConstructor
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "customer_id")
    private Long customerId;

    @Column(name = "shipping_address_id")
    private Long shippingAddressId;

    @Column(nullable = false, name = "shipping_recipient_name")
    private String shippingRecipientName;

    @Column(nullable = false, name = "shipping_phone")
    private String shippingPhone;

    @Column(nullable = false, name = "shipping_address_line")
    private String shippingAddressLine;

    @Column(nullable = false, name = "shipping_city")
    private String shippingCity;

    @Column(nullable = false, name = "shipping_province")
    private String shippingProvince;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, name = "status")
    private OrderStatus status;

    @Column(nullable = false, precision = 12, scale = 2, name = "subtotal")
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 12, scale = 2, name = "discount")
    private BigDecimal discount;

    @Column(nullable = false, precision = 12, scale = 2, name = "total")
    private BigDecimal total;

    @Column(nullable = false, name = "created_at")
    private LocalDateTime createdAt;

    @Column(nullable = false, name = "updated_at")
    private LocalDateTime updatedAt;
}
