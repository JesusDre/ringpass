package com.ringpass.repository;

import com.ringpass.model.Venue;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VenueRepository extends JpaRepository<Venue, Long> {
    @Query("""
            select v from Venue v
            where (:q is null or lower(v.name) like :q or lower(v.city) like :q or lower(v.state) like :q)
              and (:active is null or v.active = :active)
            """)
    Page<Venue> search(@Param("q") String q, @Param("active") Boolean active, Pageable pageable);

    boolean existsByNameIgnoreCaseAndCityIgnoreCase(String name, String city);

    boolean existsByNameIgnoreCaseAndCityIgnoreCaseAndIdNot(String name, String city, Long id);
}
