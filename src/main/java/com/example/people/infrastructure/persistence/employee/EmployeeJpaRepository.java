package com.example.people.infrastructure.persistence.employee;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface EmployeeJpaRepository extends JpaRepository<EmployeeJpaEntity, UUID>,
        JpaSpecificationExecutor<EmployeeJpaEntity> {

    boolean existsByEmail(String email);

    /** {@code SELECT ... FOR UPDATE} no PostgreSQL e no H2 (ADR 0015). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from EmployeeJpaEntity e where e.id = :id")
    Optional<EmployeeJpaEntity> findByIdForUpdate(@Param("id") UUID id);
}
