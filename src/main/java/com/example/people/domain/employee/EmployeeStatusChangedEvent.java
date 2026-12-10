package com.example.people.domain.employee;

import com.example.people.domain.shared.DomainEvent;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Situação do colaborador mudou (spec, seção 3). Sem nome nem e-mail (ADR 0005). */
public record EmployeeStatusChangedEvent(UUID eventId, Instant occurredAt, UUID employeeId,
        EmployeeStatus previousStatus, EmployeeStatus newStatus) implements DomainEvent {

    public static final String TYPE = "EmployeeStatusChangedEvent";

    public EmployeeStatusChangedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(employeeId, "employeeId");
        Objects.requireNonNull(previousStatus, "previousStatus");
        Objects.requireNonNull(newStatus, "newStatus");
        if (previousStatus == newStatus) {
            // regra 3: sem mudança, sem evento
            throw new IllegalArgumentException("Status did not change: " + newStatus);
        }
    }

    /** Evento da mudança de {@code before} para {@code after}, com id novo e data do {@code clock}. */
    public static EmployeeStatusChangedEvent of(Employee before, Employee after, Clock clock) {
        return new EmployeeStatusChangedEvent(UUID.randomUUID(), Instant.now(clock), after.id(), before.status(),
                after.status());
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
