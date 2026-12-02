package com.example.E_commerce.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@Entity
@NoArgsConstructor
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, name = "method")
    private PaymentMethod method;

    @Column(nullable = false, precision = 12, scale = 2, name = "amount")
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, name = "status")
    private PaymentStatus status;

    @Column(name = "transection_ref")
    private String transectionRef;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "payway_tran_id", length = 20)
    private String paywayTranId;

    @Column(name = "payway_apv", length = 50)
    private String paywayApv;

    @Column(name = "payway_status", length = 30)
    private String paywayStatus;

    @Column(name = "payway_qr_string", columnDefinition = "text")
    private String paywayQrString;

    @Column(name = "payway_qr_image", columnDefinition = "text")
    private String paywayQrImage;

    @Column(name = "payway_qr_deeplink", columnDefinition = "text")
    private String paywayQrDeeplink;

    @Column(name = "payway_qr_app_store", length = 255)
    private String paywayQrAppStore;

    @Column(name = "payway_qr_play_store", length = 255)
    private String paywayQrPlayStore;

    @Column(name = "payway_qr_expires_at")
    private LocalDateTime paywayQrExpiresAt;
}
