package com.ringpass.ringmatch;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RmBoutRepository extends Repository<RmBout, Long> {
    /** Cartelera de un evento con ambos peleadores, en orden. */
    @Query("""
            select b from RmBout b
            join fetch b.redCorner r left join fetch r.gym
            join fetch b.blueCorner bl left join fetch bl.gym
            left join fetch b.weightCategory
            where b.eventId = :eventId
            order by b.boutOrder
            """)
    List<RmBout> card(@Param("eventId") Long eventId);

    /** Número de peleas por evento: [eventId, cantidad]. */
    @Query("select b.eventId, count(b) from RmBout b where b.eventId in :ids group by b.eventId")
    List<Object[]> countByEvent(@Param("ids") Collection<Long> ids);
}
