package com.example.people.domain.employee;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Colaborador. Nasce válido e sempre {@link EmployeeStatus#ACTIVE} (spec,
 * regras do colaborador). Guarda só os ids do departamento e do cargo: são
 * outros agregados.
 */
public final class Employee {

    private final UUID id;
    private final EmployeeName name;
    private final Email email;
    private final UUID departmentId;
    private final UUID positionId;
    private final EmployeeStatus status;
    private final Instant createdAt;

    private Employee(UUID id, EmployeeName name, Email email, UUID departmentId, UUID positionId,
            EmployeeStatus status, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.email = Objects.requireNonNull(email, "email");
        this.departmentId = Objects.requireNonNull(departmentId, "departmentId");
        this.positionId = Objects.requireNonNull(positionId, "positionId");
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    /** Cria um colaborador novo, ativo, com id gerado e data de criação do {@code clock}. */
    public static Employee create(EmployeeName name, Email email, UUID departmentId, UUID positionId,
            Clock clock) {
        return new Employee(UUID.randomUUID(), name, email, departmentId, positionId, EmployeeStatus.ACTIVE,
                Instant.now(clock));
    }

    /** Reconstrói um colaborador já existente (ex.: lido do banco). */
    public static Employee restore(UUID id, EmployeeName name, Email email, UUID departmentId, UUID positionId,
            EmployeeStatus status, Instant createdAt) {
        return new Employee(id, name, email, departmentId, positionId, status, createdAt);
    }

    public UUID id() {
        return id;
    }

    public EmployeeName name() {
        return name;
    }

    public Email email() {
        return email;
    }

    public UUID departmentId() {
        return departmentId;
    }

    public UUID positionId() {
        return positionId;
    }

    public EmployeeStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
