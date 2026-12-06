package com.ringpass.ringmatch;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

/** Gimnasio de RingMatch (vista rm_gyms). */
@Entity
@Immutable
@Table(name = "rm_gyms")
@Getter
public class RmGym {
    @Id
    private Long id;

    @Column(length = 120)
    private String name;
}
