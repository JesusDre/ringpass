package com.ringpass.repository;

import com.ringpass.model.Ticket;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    @Query("""
            select t from Ticket t join fetch t.order o join fetch t.zone z join fetch z.zoneType
            join fetch o.eventSales s join fetch s.venue
            where o.user.id = :userId order by o.createdAt desc, t.seq
            """)
    List<Ticket> findMine(@Param("userId") Long userId);

    /** Para validar en puerta: bloquea el boleto para que dos escaneos simultáneos no lo usen dos veces. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t join fetch t.order o join fetch o.eventSales join fetch t.zone z join fetch z.zoneType where t.id = :id")
    Optional<Ticket> lockById(@Param("id") Long id);

    List<Ticket> findAllByOrderId(Long orderId);
}
