package com.ringpass.ringmatch;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

/** Pelea de la cartelera de RingMatch (vista rm_bouts): esquina roja contra esquina azul. */
@Entity
@Immutable
@Table(name = "rm_bouts")
@Getter
public class RmBout {
    @Id
    private Long id;

    @Column(name = "event_id")
    private Long eventId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "red_corner_id")
    private RmBoxer redCorner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "blue_corner_id")
    private RmBoxer blueCorner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "weight_category_id")
    private RmWeightCategory weightCategory;

    @Column(name = "bout_order")
    private int boutOrder;

    private int rounds;
}
