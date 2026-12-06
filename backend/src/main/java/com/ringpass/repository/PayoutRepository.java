package com.ringpass.repository;

import com.ringpass.model.Payout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PayoutRepository extends JpaRepository<Payout, Long> {
    @Query("select coalesce(sum(p.amount), 0) from Payout p where p.boxerId = :boxerId")
    BigDecimal paidToBoxer(@Param("boxerId") Long boxerId);

    @Query("select p.boxerId, sum(p.amount) from Payout p group by p.boxerId")
    List<Object[]> paidByBoxer();

    @Query("select p from Payout p join fetch p.registeredBy order by p.paidAt desc, p.id desc")
    List<Payout> history();
}
