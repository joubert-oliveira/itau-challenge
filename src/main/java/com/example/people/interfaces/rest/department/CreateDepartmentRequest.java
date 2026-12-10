package com.example.people.interfaces.rest.department;

import com.example.people.application.department.CreateDepartmentCommand;

/** Corpo do POST /api/v1/departments. Sem validação aqui: o domínio valida (ADR 0009). */
public record CreateDepartmentRequest(String name, String costCenterCode) {

    CreateDepartmentCommand toCommand() {
        return new CreateDepartmentCommand(name, costCenterCode);
    }
}
