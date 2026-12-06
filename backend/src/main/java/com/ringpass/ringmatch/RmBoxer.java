package com.ringpass.ringmatch;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

/** Peleador de RingMatch (vista rm_boxers). Solo datos públicos: nombre, gimnasio y categoría. */
@Entity
@Immutable
@Table(name = "rm_boxers")
@Getter
public class RmBoxer {
    @Id
    private Long id;

    @Column(name = "first_name", length = 80)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gym_id")
    private RmGym gym;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "weight_category_id")
    private RmWeightCategory weightCategory;

    private boolean active;

    public String getFullName() {
        return firstName + " " + lastName;
    }
}
