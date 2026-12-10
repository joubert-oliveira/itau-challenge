package com.example.people.domain.department;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Departamento. Nasce válido: nome e centro de custo já validados pelos value objects. */
public final class Department {

    private final UUID id;
    private final DepartmentName name;
    private final CostCenterCode costCenterCode;
    private final Instant createdAt;

    private Department(UUID id, DepartmentName name, CostCenterCode costCenterCode, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.costCenterCode = Objects.requireNonNull(costCenterCode, "costCenterCode");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    /** Cria um departamento novo, com id gerado e data de criação do {@code clock}. */
    public static Department create(DepartmentName name, CostCenterCode costCenterCode, Clock clock) {
        return new Department(UUID.randomUUID(), name, costCenterCode, Instant.now(clock));
    }

    /** Reconstrói um departamento já existente (ex.: lido do banco). */
    public static Department restore(UUID id, DepartmentName name, CostCenterCode costCenterCode, Instant createdAt) {
        return new Department(id, name, costCenterCode, createdAt);
    }

    public UUID id() {
        return id;
    }

    public DepartmentName name() {
        return name;
    }

    public CostCenterCode costCenterCode() {
        return costCenterCode;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
