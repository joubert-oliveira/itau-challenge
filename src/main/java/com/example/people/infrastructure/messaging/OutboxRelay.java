package com.example.people.infrastructure.messaging;

import com.example.people.infrastructure.persistence.outbox.OutboxMessage;
import com.example.people.infrastructure.persistence.outbox.OutboxStore;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Publicador agendado do outbox (spec, seção 3; ADR 0014): lê os pendentes
 * em ordem, publica um a um e marca {@code published_at}. Na primeira falha
 * para o lote, para não publicar fora de ordem; a próxima rodada recomeça
 * do mesmo evento.
 *
 * <p>{@code people.outbox.relay.enabled=false} desliga o publicador (testes
 * que precisam ver o outbox parado).
 */
@Component
@ConditionalOnProperty(name = "people.outbox.relay.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelay {

    private static final Logger LOG = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxStore store;
    private final EventPublisher publisher;
    private final Clock clock;
    private final int batchSize;

    public OutboxRelay(OutboxStore store, EventPublisher publisher, Clock clock,
            @Value("${people.outbox.batch-size:100}") int batchSize) {
        this.store = store;
        this.publisher = publisher;
        this.clock = clock;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${people.outbox.publish-interval-ms:1000}")
    public void publishPending() {
        for (OutboxMessage message : store.pending(batchSize)) {
            try {
                publisher.publish(message);
            } catch (RuntimeException e) {
                LOG.warn("Outbox publish failed, will retry: eventId={}, type={}, error={}",
                        message.eventId(), message.eventType(), e.getClass().getSimpleName());
                return;
            }
            store.markPublished(message.eventId(), Instant.now(clock));
        }
    }
}
