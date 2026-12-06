package com.ringpass.repository;

import com.ringpass.model.EventZone;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EventZoneRepository extends JpaRepository<EventZone, Long> {
    @Query("""
            select z from EventZone z join fetch z.zoneType t
            where z.eventSales.id = :salesId
            order by t.sortOrder, t.name
            """)
    List<EventZone> findForSales(@Param("salesId") Long salesId);

    /** Resumen por venta: [salesId, precio mínimo, lugares disponibles]. */
    @Query("""
            select z.eventSales.id, min(z.price), sum(z.capacity - z.sold)
            from EventZone z where z.eventSales.id in :ids group by z.eventSales.id
            """)
    List<Object[]> summaryBySales(@Param("ids") Collection<Long> salesIds);

    /**
     * Bloquea la fila de la zona (SELECT ... FOR UPDATE) hasta terminar la transacción: dos compras
     * simultáneas de la misma zona se atienden una tras otra, así nunca se vende de más.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select z from EventZone z join fetch z.eventSales join fetch z.zoneType where z.id = :id")
    Optional<EventZone> lockById(@Param("id") Long id);
}
