package com.example.people.infrastructure.persistence.employee;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

interface EmployeeJpaRepository extends JpaRepository<EmployeeJpaEntity, UUID>,
        JpaSpecificationExecutor<EmployeeJpaEntity> {

    boolean existsByEmail(String email);
}
