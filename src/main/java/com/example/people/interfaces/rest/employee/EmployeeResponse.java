package com.example.people.interfaces.rest.employee;

import com.example.people.application.employee.EmployeeResult;
import java.time.Instant;
import java.util.UUID;

/** Colaborador na resposta da API (spec, seção 2). Departamento e cargo só por id. */
public record EmployeeResponse(UUID id, String name, String email, UUID departmentId, UUID positionId,
        String status, Instant createdAt) {

    static EmployeeResponse from(EmployeeResult result) {
        return new EmployeeResponse(result.id(), result.name(), result.email(), result.departmentId(),
                result.positionId(), result.status(), result.createdAt());
    }

    /** Não expõe nome nem e-mail em logs (ADR 0005). */
    @Override
    public String toString() {
        return "EmployeeResponse[id=" + id + "]";
    }
}
