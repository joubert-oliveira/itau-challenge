package com.example.people.domain.employee;

import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.position.PositionRepository;
import java.util.Objects;
import java.util.UUID;

/**
 * Serviço de domínio: confere que o departamento e o cargo citados existem
 * (ADR 0012). A chave estrangeira do banco cobre o que mudar entre a
 * verificação e o INSERT.
 */
public final class EmployeeReferences {

    private final DepartmentRepository departments;
    private final PositionRepository positions;

    public EmployeeReferences(DepartmentRepository departments, PositionRepository positions) {
        this.departments = Objects.requireNonNull(departments, "departments");
        this.positions = Objects.requireNonNull(positions, "positions");
    }

    /** @throws com.example.people.domain.shared.UnprocessableReferenceException se um dos dois não existe */
    public void ensureExist(UUID departmentId, UUID positionId) {
        if (!departments.existsById(departmentId)) {
            throw EmployeeErrors.departmentNotFound();
        }
        if (!positions.existsById(positionId)) {
            throw EmployeeErrors.positionNotFound();
        }
    }
}
