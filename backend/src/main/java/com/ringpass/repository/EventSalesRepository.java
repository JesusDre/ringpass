package com.ringpass.repository;

import com.ringpass.model.EventSales;
import com.ringpass.model.SalesStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EventSalesRepository extends JpaRepository<EventSales, Long> {
    @EntityGraph(attributePaths = {"organizer", "venue"})
    List<EventSales> findAllByEventIdIn(Collection<Long> eventIds);

    @EntityGraph(attributePaths = {"organizer", "venue"})
    Optional<EventSales> findByEventId(Long eventId);

    boolean existsByEventId(Long eventId);

    Optional<EventSales> findByEventIdAndOrganizerId(Long eventId, Long organizerId);

    @EntityGraph(attributePaths = {"venue"})
    List<EventSales> findAllByOrganizerIdOrderByIdDesc(Long organizerId);

    List<EventSales> findAllBySalesStatusNot(SalesStatus status);

    /**
     * Catálogo público: ventas en los estados dados de eventos aún por realizarse, con su evento de
     * RingMatch. Cada fila es [EventSales, RmEvent].
     */
    @Query(value = """
            select s, e from EventSales s join fetch s.venue v
            join com.ringpass.ringmatch.RmEvent e on e.id = s.eventId
            where s.salesStatus in :statuses and e.eventDate >= :from
              and (:to is null or e.eventDate < :to)
              and (:state is null or v.state = :state)
              and (:q is null or lower(e.name) like :q or lower(v.name) like :q or lower(v.city) like :q)
            order by e.eventDate
            """, countQuery = """
            select count(s) from EventSales s join s.venue v
            join com.ringpass.ringmatch.RmEvent e on e.id = s.eventId
            where s.salesStatus in :statuses and e.eventDate >= :from
              and (:to is null or e.eventDate < :to)
              and (:state is null or v.state = :state)
              and (:q is null or lower(e.name) like :q or lower(v.name) like :q or lower(v.city) like :q)
            """)
    Page<Object[]> publicCatalog(@Param("statuses") Collection<SalesStatus> statuses,
                                 @Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                 @Param("state") String state, @Param("q") String q, Pageable pageable);

    /** Estados (de la República) donde hay funciones en el catálogo, para el filtro. */
    @Query("""
            select distinct v.state from EventSales s join s.venue v
            join com.ringpass.ringmatch.RmEvent e on e.id = s.eventId
            where s.salesStatus in :statuses and e.eventDate >= :from
            order by v.state
            """)
    List<String> catalogStates(@Param("statuses") Collection<SalesStatus> statuses, @Param("from") LocalDateTime from);

    /** Eventos donde el taquillero está asignado. */
    @Query("select s from EventSales s join s.staff u join fetch s.venue where u.id = :staffId")
    List<EventSales> findAssignedToStaff(@Param("staffId") Long staffId);

    @Query("select count(s) > 0 from EventSales s join s.staff u where s.id = :salesId and u.id = :staffId")
    boolean isStaffAssigned(@Param("salesId") Long salesId, @Param("staffId") Long staffId);
}
