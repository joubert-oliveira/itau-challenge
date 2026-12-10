package com.example.people.domain.employee;

import com.example.people.domain.shared.DomainEvent;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Colaborador criado (spec, seção 3). Sem nome nem e-mail (ADR 0005). */
public record EmployeeCreatedEvent(UUID eventId, Instant occurredAt, UUID employeeId, UUID departmentId,
        UUID positionId, EmployeeStatus status) implements DomainEvent {

    public static final String TYPE = "EmployeeCreatedEvent";

    public EmployeeCreatedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(employeeId, "employeeId");
        Objects.requireNonNull(departmentId, "departmentId");
        Objects.requireNonNull(positionId, "positionId");
        Objects.requireNonNull(status, "status");
    }

    /** Evento da criação de {@code employee}, com id novo e data do {@code clock}. */
    public static EmployeeCreatedEvent of(Employee employee, Clock clock) {
        return new EmployeeCreatedEvent(UUID.randomUUID(), Instant.now(clock), employee.id(),
                employee.departmentId(), employee.positionId(), employee.status());
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public UUID aggregateId() {
        return employeeId;
    }
}
