package com.ringpass.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Cargos vigentes a partir de {@link #validFrom}. No se edita: para cambiar los cargos se crea
 * una configuración nueva, así cada orden y donación conserva los cargos con que se cobró.
 */
@Entity
@Table(name = "fee_configs")
@Getter @Setter @NoArgsConstructor
public class FeeConfig {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Porcentaje sobre el subtotal de boletos (0–30). */
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal ticketFeePercent;

    /** Monto fijo por boleto en MXN (0–200). */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ticketFeeFixed;

    /** Porcentaje que retiene la plataforma de cada donación (0–20). */
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal donationFeePercent;

    @Column(nullable = false, unique = true)
    private LocalDateTime validFrom;

    @Column(length = 255)
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @CreationTimestamp @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
