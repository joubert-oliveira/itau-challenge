package com.example.people.application.employee;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento de colaborador recebido por um consumidor, já lido do envelope
 * (spec, seção 3). Igual para Kafka e Spring Events. Só ids, tipo, status
 * e data (ADR 0005).
 *
 * @param previousStatus nulo quando o evento não muda status (criação)
 * @param newStatus status depois do evento; na criação, o status inicial
 */
public record EmployeeEventMessage(UUID eventId, String type, Instant occurredAt, UUID employeeId,
        String previousStatus, String newStatus) {

    public EmployeeEventMessage {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(employeeId, "employeeId");
        Objects.requireNonNull(newStatus, "newStatus");
    }
}
