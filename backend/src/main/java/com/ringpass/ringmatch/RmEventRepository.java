package com.ringpass.ringmatch;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Solo lectura: extiende Repository (no JpaRepository) para no exponer save/delete. */
public interface RmEventRepository extends Repository<RmEvent, Long> {
    Optional<RmEvent> findById(Long id);

    List<RmEvent> findAllByIdIn(Collection<Long> ids);

    /** Eventos que pueden venderse: publicados o con postulaciones cerradas, y aún por realizarse. */
    @Query("""
            select e from RmEvent e
            where e.status in :statuses and e.eventDate >= :from
              and (:q is null or lower(e.name) like :q or lower(e.venue) like :q)
            """)
    Page<RmEvent> searchUpcoming(@Param("statuses") Collection<String> statuses, @Param("from") LocalDateTime from,
                                 @Param("q") String q, Pageable pageable);
}
