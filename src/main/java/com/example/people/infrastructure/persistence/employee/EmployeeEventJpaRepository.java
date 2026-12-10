package com.example.people.infrastructure.persistence.employee;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface EmployeeEventJpaRepository extends JpaRepository<EmployeeEventJpaEntity, UUID> {

    boolean existsByEventId(UUID eventId);
}
