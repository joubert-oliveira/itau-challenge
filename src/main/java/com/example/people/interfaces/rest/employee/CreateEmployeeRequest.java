package com.example.people.interfaces.rest.employee;

import com.example.people.application.employee.CreateEmployeeCommand;
import java.util.UUID;

/**
 * Corpo do POST /api/v1/employees. Sem validação aqui: o domínio valida
 * (ADR 0009). Id que não é UUID falha na leitura do JSON (MALFORMED_REQUEST).
 */
public record CreateEmployeeRequest(String name, String email, UUID departmentId, UUID positionId) {

    CreateEmployeeCommand toCommand() {
        return new CreateEmployeeCommand(name, email, departmentId, positionId);
    }

    /** Não expõe nome nem e-mail em logs (ADR 0005). */
    @Override
    public String toString() {
        return "CreateEmployeeRequest[departmentId=" + departmentId + ", positionId=" + positionId + "]";
    }
}
