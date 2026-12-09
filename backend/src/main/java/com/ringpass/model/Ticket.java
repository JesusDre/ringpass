package com.ringpass.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/** Boleto individual. status: VALID, USED o CANCELLED. */
@Entity
@Table(name = "tickets")
@Getter @Setter @NoArgsConstructor
public class Ticket {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_zone_id")
    private EventZone zone;

    /** Número de boleto dentro de la orden (1..n). */
    @Column(nullable = false)
    private int seq;

    @Column(nullable = false, unique = true, length = 24)
    private String code;

    @Column(nullable = false, length = 20)
    private String status = "VALID";

    private LocalDateTime usedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "used_by")
    private User usedBy;

    @CreationTimestamp @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
