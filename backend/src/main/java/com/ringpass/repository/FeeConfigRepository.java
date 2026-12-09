package com.ringpass.repository;

import com.ringpass.model.FeeConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FeeConfigRepository extends JpaRepository<FeeConfig, Long> {
    /** La vigente en un momento dado: la de inicio más reciente que ya empezó. */
    Optional<FeeConfig> findFirstByValidFromLessThanEqualOrderByValidFromDesc(LocalDateTime at);

    List<FeeConfig> findAllByOrderByValidFromDesc();

    boolean existsByValidFrom(LocalDateTime validFrom);
}
