package com.example.people.interfaces.rest.department;

import com.example.people.application.department.DepartmentResult;
import java.time.Instant;
import java.util.UUID;

/** Departamento na resposta da API (spec, seção 2). */
public record DepartmentResponse(UUID id, String name, String costCenterCode, Instant createdAt) {

    static DepartmentResponse from(DepartmentResult result) {
        return new DepartmentResponse(result.id(), result.name(), result.costCenterCode(), result.createdAt());
    }
}
