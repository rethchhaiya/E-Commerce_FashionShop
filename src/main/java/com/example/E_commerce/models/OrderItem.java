package com.example.E_commerce.models;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter 
@Getter 
@Entity
@NoArgsConstructor
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "order_id")
    private Long orderId;

    @Column(nullable = false, name = "variant_id")
    private Long variantId;

    @Column(nullable = false, name = "quantity")
    private Integer quantity;

    @Column(nullable = false, precision = 12, scale = 2, name = "unit_price")
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 12, scale = 2, name = "unit_cost")
    private BigDecimal unitCost;
}
