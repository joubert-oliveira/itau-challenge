package com.example.people.application.employee;

import com.example.people.domain.employee.Employee;
import java.time.Instant;
import java.util.UUID;

/** Colaborador devolvido pelos casos de uso. Nunca expõe a entidade de domínio. */
public record EmployeeResult(UUID id, String name, String email, UUID departmentId, UUID positionId,
        String status, Instant createdAt) {

    static EmployeeResult from(Employee employee) {
        return new EmployeeResult(
                employee.id(),
                employee.name().value(),
                employee.email().value(),
                employee.departmentId(),
                employee.positionId(),
                employee.status().name(),
                employee.createdAt());
    }

    /** Não expõe nome nem e-mail em logs (ADR 0005). */
    @Override
    public String toString() {
        return "EmployeeResult[id=" + id + "]";
    }
}
