package com.ringpass.repository;

import com.ringpass.model.PaymentMethod;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentMethodRepository extends JpaRepository<PaymentMethod, Long> {
    @Query("""
            select p from PaymentMethod p
            where (:q is null or lower(p.name) like :q or lower(p.code) like :q)
              and (:active is null or p.active = :active)
            """)
    Page<PaymentMethod> search(@Param("q") String q, @Param("active") Boolean active, Pageable pageable);

    boolean existsByCodeIgnoreCase(String code);

    java.util.Optional<PaymentMethod> findByCodeAndActiveTrue(String code);

    java.util.List<PaymentMethod> findAllByActiveTrueOrderByName();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
