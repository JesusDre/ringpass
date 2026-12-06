package com.ringpass.ringmatch;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

/** Categoría de peso de RingMatch (vista rm_weight_categories). */
@Entity
@Immutable
@Table(name = "rm_weight_categories")
@Getter
public class RmWeightCategory {
    @Id
    private Long id;

    @Column(length = 60)
    private String name;
}
