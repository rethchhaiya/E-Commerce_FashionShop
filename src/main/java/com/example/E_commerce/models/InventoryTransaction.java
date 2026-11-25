package com.example.E_commerce.models;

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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@Entity
@NoArgsConstructor
@Table(name = "inventory_transactions")
public class InventoryTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "variant_id")
    private Long variantId;

    @Column(nullable = false, name = "change_qty")
    private Integer changeQty;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, name = "reason")
    private InventoryReason reason;

    @Column(name = "order_id")
    private Long orderId;

    @Column(nullable = false, name = "created_by")
    private Long createdBy;

    @Column(name = "note")
    private String note;

    @Column(nullable = false, name = "created_at")
    private LocalDateTime createdAt;
}
