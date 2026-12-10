package com.example.people.infrastructure.messaging;

import java.util.UUID;

/** Evento do Spring Events no perfil {@code standalone}: o mesmo envelope JSON do Kafka. */
public record OutboxEventPublished(UUID eventId, String payload) {
}
