package com.example.people.infrastructure.persistence.department;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface DepartmentJpaRepository extends JpaRepository<DepartmentJpaEntity, UUID> {

    boolean existsByNameKey(String nameKey);

    Optional<DepartmentJpaEntity> findByNameKey(String nameKey);

    boolean existsByCostCenterCode(String costCenterCode);
}
