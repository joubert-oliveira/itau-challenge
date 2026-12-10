package com.example.people.application.department;

import com.example.people.domain.department.Department;
import java.time.Instant;
import java.util.UUID;

/** Departamento devolvido pelos casos de uso. Nunca expõe a entidade de domínio. */
public record DepartmentResult(UUID id, String name, String costCenterCode, Instant createdAt) {

    static DepartmentResult from(Department department) {
        return new DepartmentResult(
                department.id(),
                department.name().value(),
                department.costCenterCode().value(),
                department.createdAt());
    }
}
