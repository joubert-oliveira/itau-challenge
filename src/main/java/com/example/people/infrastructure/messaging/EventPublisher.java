package com.example.people.infrastructure.messaging;

import com.example.people.infrastructure.persistence.outbox.OutboxMessage;

/**
 * Publica um evento do outbox (spec, seção 3): Kafka no perfil {@code app},
 * Spring Events no {@code standalone}.
 */
public interface EventPublisher {

    /**
     * Retorna só depois de o destino aceitar o evento.
     *
     * @throws EventPublishException se não foi possível publicar
     */
    void publish(OutboxMessage message);
}
