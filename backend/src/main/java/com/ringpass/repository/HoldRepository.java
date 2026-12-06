package com.ringpass.repository;

import com.ringpass.model.Hold;
import com.ringpass.model.HoldStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface HoldRepository extends JpaRepository<Hold, Long> {
    /** Lugares apartados vigentes en una zona. */
    @Query("select coalesce(sum(h.quantity), 0) from Hold h where h.zone.id = :zoneId and h.status = 'ACTIVE' and h.expiresAt > :now")
    long heldInZone(@Param("zoneId") Long zoneId, @Param("now") LocalDateTime now);

    /** Apartados vigentes por zona: [zoneId, cantidad]. */
    @Query("""
            select h.zone.id, sum(h.quantity) from Hold h
            where h.zone.id in :zoneIds and h.status = 'ACTIVE' and h.expiresAt > :now group by h.zone.id
            """)
    List<Object[]> heldByZone(@Param("zoneIds") Collection<Long> zoneIds, @Param("now") LocalDateTime now);

    @Query("""
            select h from Hold h join fetch h.zone z join fetch z.zoneType join fetch z.eventSales s
            where h.id = :id and h.user.id = :userId
            """)
    Optional<Hold> findOwn(@Param("id") Long id, @Param("userId") Long userId);

    /** Apartados activos del usuario para un evento (se liberan al crear uno nuevo). */
    @Query("select h from Hold h where h.user.id = :userId and h.status = 'ACTIVE' and h.zone.eventSales.id = :salesId")
    List<Hold> activeForUserAndSales(@Param("userId") Long userId, @Param("salesId") Long salesId);

    @Modifying
    @Query("update Hold h set h.status = :expired where h.status = :active and h.expiresAt <= :now")
    int expireOld(@Param("now") LocalDateTime now, @Param("active") HoldStatus active, @Param("expired") HoldStatus expired);

    @Query("select h from Hold h where h.status = 'ACTIVE' and h.zone.eventSales.id = :salesId")
    List<Hold> activeForSales(@Param("salesId") Long salesId);
}
