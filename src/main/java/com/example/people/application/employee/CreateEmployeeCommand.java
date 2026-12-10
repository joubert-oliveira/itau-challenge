package com.example.people.application.employee;

import java.util.UUID;

/** Dados de entrada para criar um colaborador, ainda sem validação (o domínio valida). */
public record CreateEmployeeCommand(String name, String email, UUID departmentId, UUID positionId) {

    /** Não expõe nome nem e-mail em logs (ADR 0005). */
    @Override
    public String toString() {
        return "CreateEmployeeCommand[departmentId=" + departmentId + ", positionId=" + positionId + "]";
    }
}
