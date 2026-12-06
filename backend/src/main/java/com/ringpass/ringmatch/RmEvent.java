package com.ringpass.ringmatch;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

/** Evento de RingMatch (vista rm_events). */
@Entity
@Immutable
@Table(name = "rm_events")
@Getter
public class RmEvent {
    /** Estados de RingMatch en los que un evento puede tener venta de boletos. */
    public static final java.util.List<String> SELLABLE = java.util.List.of("PUBLISHED", "CLOSED");
    public static final String CANCELLED = "CANCELLED";

    @Id
    private Long id;

    @Column(length = 150)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(name = "event_date")
    private LocalDateTime eventDate;

    /** Sede escrita en RingMatch (texto libre). */
    @Column(length = 200)
    private String venue;

    /** DRAFT, PUBLISHED, CLOSED, FINISHED o CANCELLED (como texto para no acoplarse al enum de RingMatch). */
    @Column(length = 20)
    private String status;
}
