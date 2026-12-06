package com.ringpass.repository;

import com.ringpass.model.Role;
import com.ringpass.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Búsqueda de usuarios con filtros opcionales (null = sin filtro). */
    @Query("""
            select u from User u left join u.organizer o
            where (:q is null or lower(u.email) like :q or lower(concat(u.firstName, ' ', u.lastName)) like :q)
              and (:role is null or u.role = :role)
              and (:active is null or u.active = :active)
              and (:organizerId is null or o.id = :organizerId)
            """)
    Page<User> search(@Param("q") String q, @Param("role") Role role, @Param("active") Boolean active,
                      @Param("organizerId") Long organizerId, Pageable pageable);

    Optional<User> findByIdAndOrganizerId(Long id, Long organizerId);
}
