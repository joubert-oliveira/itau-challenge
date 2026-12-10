package com.example.people.domain.shared;

import java.time.Instant;
import java.util.UUID;

/**
 * Fato de negócio que outros sistemas precisam saber (ADR 0003). Leva só
 * ids, status e datas (ADR 0005).
 */
public interface DomainEvent {

    UUID eventId();

    /** Nome do evento no envelope (spec, seção 3), ex.: {@code EmployeeCreatedEvent}. */
    String type();

    /** Id do agregado; vira a chave da mensagem no Kafka. */
    UUID aggregateId();

    Instant occurredAt();
}
