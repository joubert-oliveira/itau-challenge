package com.example.people.infrastructure.persistence.department;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface DepartmentJpaRepository extends JpaRepository<DepartmentJpaEntity, UUID> {

    boolean existsByNameKey(String nameKey);

    boolean existsByCostCenterCode(String costCenterCode);
}
