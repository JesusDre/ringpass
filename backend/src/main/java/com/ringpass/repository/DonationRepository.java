package com.ringpass.repository;

import com.ringpass.model.Donation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DonationRepository extends JpaRepository<Donation, Long> {
    /** Por peleador en un evento: [boxerId, total, donantes distintos, nombre]. */
    @Query("""
            select d.boxerId, sum(d.amount), count(distinct d.user.id), max(d.boxerName) from Donation d
            where d.eventId = :eventId group by d.boxerId
            """)
    List<Object[]> summaryByEvent(@Param("eventId") Long eventId);

    @Query("select d from Donation d join fetch d.user where d.eventId = :eventId and d.message is not null order by d.createdAt desc")
    List<Donation> recentWithMessage(@Param("eventId") Long eventId, Pageable pageable);

    @Query("select d from Donation d join fetch d.payment p join fetch p.method where d.user.id = :userId order by d.createdAt desc")
    List<Donation> findMine(@Param("userId") Long userId);

    /** Totales por peleador: [boxerId, nombre, bruto, comisión, neto, donaciones]. */
    @Query("""
            select d.boxerId, max(d.boxerName), sum(d.amount), sum(d.platformFee), sum(d.netAmount), count(d)
            from Donation d group by d.boxerId order by sum(d.netAmount) desc
            """)
    List<Object[]> totalsByBoxer();

    @Query("select coalesce(sum(d.netAmount), 0) from Donation d where d.boxerId = :boxerId")
    java.math.BigDecimal netForBoxer(@Param("boxerId") Long boxerId);

    @Query("select max(d.boxerName) from Donation d where d.boxerId = :boxerId")
    String nameOf(@Param("boxerId") Long boxerId);
}
