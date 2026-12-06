package com.ringpass.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/** Venta de boletos de un evento de RingMatch: quién la organiza, dónde y en qué estado está. */
@Entity
@Table(name = "event_sales")
@Getter @Setter @NoArgsConstructor
public class EventSales {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Id del evento en RingMatch (vista rm_events). */
    @Column(nullable = false, unique = true)
    private Long eventId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizer_id")
    private User organizer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venue_id")
    private Venue venue;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private SalesStatus salesStatus = SalesStatus.DRAFT;

    private LocalDateTime salesStart;
    private LocalDateTime salesEnd;

    @Column(nullable = false)
    private int maxPerOrder = 6;

    private LocalDateTime cancelledAt;

    /** Taquilleros que pueden validar boletos de este evento. */
    @ManyToMany
    @JoinTable(name = "event_staff", joinColumns = @JoinColumn(name = "event_sales_id"),
            inverseJoinColumns = @JoinColumn(name = "staff_id"))
    private Set<User> staff = new HashSet<>();

    @Version
    private long version;

    @CreationTimestamp @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp @Column(nullable = false)
    private LocalDateTime updatedAt;
}
