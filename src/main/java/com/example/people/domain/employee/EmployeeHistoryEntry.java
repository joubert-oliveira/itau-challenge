package com.example.people.domain.employee;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Linha do histórico de eventos de um colaborador (tabela
 * {@code employee_events}). {@code previousStatus} é nulo na criação.
 */
public final class EmployeeHistoryEntry {

    private final UUID id;
    private final UUID eventId;
    private final UUID employeeId;
    private final String eventType;
    private final EmployeeStatus previousStatus;
    private final EmployeeStatus newStatus;
    private final Instant occurredAt;
    private final Instant recordedAt;

    private EmployeeHistoryEntry(UUID id, UUID eventId, UUID employeeId, String eventType,
            EmployeeStatus previousStatus, EmployeeStatus newStatus, Instant occurredAt, Instant recordedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.eventId = Objects.requireNonNull(eventId, "eventId");
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId");
        this.eventType = Objects.requireNonNull(eventType, "eventType");
        this.previousStatus = previousStatus;
        this.newStatus = Objects.requireNonNull(newStatus, "newStatus");
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
        this.recordedAt = Objects.requireNonNull(recordedAt, "recordedAt");
    }

    /** Nova linha, com id gerado e {@code recordedAt} do {@code clock}. */
    public static EmployeeHistoryEntry record(UUID eventId, UUID employeeId, String eventType,
            EmployeeStatus previousStatus, EmployeeStatus newStatus, Instant occurredAt, Clock clock) {
        return new EmployeeHistoryEntry(UUID.randomUUID(), eventId, employeeId, eventType, previousStatus,
                newStatus, occurredAt, Instant.now(clock));
    }

    public UUID id() {
        return id;
    }

    public UUID eventId() {
        return eventId;
    }

    public UUID employeeId() {
        return employeeId;
    }

    public String eventType() {
        return eventType;
    }

    /** Nulo quando o evento é a criação. */
    public EmployeeStatus previousStatus() {
        return previousStatus;
    }

    public EmployeeStatus newStatus() {
        return newStatus;
    }

    public Instant occurredAt() {
        return occurredAt;
    }

    public Instant recordedAt() {
        return recordedAt;
    }
}
