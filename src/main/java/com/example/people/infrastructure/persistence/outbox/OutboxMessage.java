package com.example.people.infrastructure.persistence.outbox;

import java.util.UUID;

/** Evento do outbox pronto para publicar: o envelope JSON e a chave (ADR 0003). */
public record OutboxMessage(UUID eventId, UUID aggregateId, String eventType, String payload) {
}
