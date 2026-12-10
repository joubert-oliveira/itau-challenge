package com.example.people.infrastructure.messaging;

import com.example.people.application.employee.EmployeeEventMessage;
import com.example.people.domain.employee.EmployeeCreatedEvent;
import com.example.people.domain.shared.DomainEvent;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Converte eventos de domínio no envelope JSON da spec (seção 3) e de volta.
 * O mesmo texto vai para o outbox, para o Kafka e para o Spring Events.
 * Campos desconhecidos são ignorados na leitura: mudança de formato só
 * adiciona campos.
 */
@Component
public class EventEnvelopeCodec {

    static final int VERSION = 1;

    private final JsonMapper mapper;

    public EventEnvelopeCodec(JsonMapper mapper) {
        this.mapper = mapper;
    }

    public String write(DomainEvent event) {
        Object data = switch (event) {
            case EmployeeCreatedEvent created -> new EmployeeCreatedData(created.employeeId(),
                    created.departmentId(), created.positionId(), created.status().name());
            default -> throw new IllegalArgumentException("Unsupported event type: " + event.type());
        };
        return mapper.writeValueAsString(
                new Envelope<>(event.eventId(), event.type(), VERSION, event.occurredAt(), data));
    }

    /** @throws InvalidEventException se o texto não é um envelope de evento de colaborador conhecido */
    public EmployeeEventMessage read(String payload) {
        IncomingEnvelope envelope;
        try {
            envelope = mapper.readValue(payload, IncomingEnvelope.class);
        } catch (JacksonException e) {
            throw new InvalidEventException("Event payload is not a valid envelope.");
        }
        if (envelope == null || envelope.eventId() == null || envelope.type() == null
                || envelope.occurredAt() == null || envelope.data() == null) {
            throw new InvalidEventException("Event envelope is missing required fields.");
        }
        IncomingData data = envelope.data();
        if (EmployeeCreatedEvent.TYPE.equals(envelope.type())) {
            return message(envelope, null, data.status());
        }
        throw new InvalidEventException("Unknown event type: " + envelope.type());
    }

    private static EmployeeEventMessage message(IncomingEnvelope envelope, String previousStatus,
            String newStatus) {
        if (envelope.data().employeeId() == null || newStatus == null) {
            throw new InvalidEventException("Event data is missing required fields: eventId=" + envelope.eventId());
        }
        return new EmployeeEventMessage(envelope.eventId(), envelope.type(), envelope.occurredAt(),
                envelope.data().employeeId(), previousStatus, newStatus);
    }

    record Envelope<T>(UUID eventId, String type, int version, Instant occurredAt, T data) {
    }

    record EmployeeCreatedData(UUID employeeId, UUID departmentId, UUID positionId, String status) {
    }

    record IncomingEnvelope(UUID eventId, String type, Integer version, Instant occurredAt, IncomingData data) {
    }

    record IncomingData(UUID employeeId, String status) {
    }
}
