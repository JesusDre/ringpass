package com.ringpass.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Liquidación: dinero donado que se entregó al peleador. */
@Entity
@Table(name = "payouts")
@Getter @Setter @NoArgsConstructor
public class Payout {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long boxerId;

    @Column(nullable = false, length = 190)
    private String boxerName;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 80)
    private String reference;

    @Column(nullable = false)
    private LocalDate paidAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registered_by")
    private User registeredBy;

    @CreationTimestamp @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
