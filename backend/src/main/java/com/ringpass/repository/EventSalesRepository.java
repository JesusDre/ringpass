package com.ringpass.repository;

import com.ringpass.model.EventSales;
import com.ringpass.model.SalesStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EventSalesRepository extends JpaRepository<EventSales, Long> {
    @EntityGraph(attributePaths = {"organizer", "venue"})
    List<EventSales> findAllByEventIdIn(Collection<Long> eventIds);

    @EntityGraph(attributePaths = {"organizer", "venue"})
    Optional<EventSales> findByEventId(Long eventId);

    boolean existsByEventId(Long eventId);

    @EntityGraph(attributePaths = {"venue"})
    List<EventSales> findAllByOrganizerIdOrderByIdDesc(Long organizerId);

    List<EventSales> findAllBySalesStatusNot(SalesStatus status);
}
