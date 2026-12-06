package com.ringpass.repository;

import com.ringpass.model.ZoneType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ZoneTypeRepository extends JpaRepository<ZoneType, Long> {
    @Query("""
            select z from ZoneType z
            where (:q is null or lower(z.name) like :q or lower(z.description) like :q)
              and (:active is null or z.active = :active)
            """)
    Page<ZoneType> search(@Param("q") String q, @Param("active") Boolean active, Pageable pageable);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
