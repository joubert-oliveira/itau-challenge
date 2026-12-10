package com.example.people.domain.department;

import java.util.Optional;
import java.util.UUID;

/** Port de persistência de departamentos. Implementado na infrastructure. */
public interface DepartmentRepository {

    /**
     * Grava o departamento.
     *
     * @throws com.example.people.domain.shared.AlreadyExistsException se a
     *     constraint de unicidade do banco for violada (ADR 0007)
     */
    void save(Department department);

    Optional<Department> findById(UUID id);

    boolean existsByName(DepartmentName name);

    boolean existsByCostCenterCode(CostCenterCode costCenterCode);
}
