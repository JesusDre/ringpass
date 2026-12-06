package com.ringpass.repository;

import com.ringpass.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByHoldId(Long holdId);

    @Query("""
            select o from Order o join fetch o.zone z join fetch z.zoneType join fetch o.eventSales s
            join fetch s.venue join fetch o.payment p join fetch p.method
            where o.user.id = :userId order by o.createdAt desc
            """)
    List<Order> findMine(@Param("userId") Long userId);

    @Query("select o from Order o join fetch o.payment where o.eventSales.id = :salesId and o.status = 'PAID'")
    List<Order> findPaidBySales(@Param("salesId") Long salesId);
}
