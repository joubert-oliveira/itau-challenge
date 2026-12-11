package com.example.people.infrastructure.persistence.outbox;

import com.example.people.domain.shared.DomainEvent;
import com.example.people.domain.shared.EventOutbox;
import com.example.people.infrastructure.envelope.EventEnvelopeCodec;
import com.example.people.infrastructure.outbox.OutboxMessage;
import com.example.people.infrastructure.outbox.OutboxStore;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementa o port {@link EventOutbox}: grava o envelope JSON na transação
 * do caso de uso. Também serve o publicador ({@link OutboxStore}).
 */
@Component
class OutboxRepositoryAdapter implements EventOutbox, OutboxStore {

    private final OutboxJpaRepository jpaRepository;
    private final EventEnvelopeCodec codec;

    OutboxRepositoryAdapter(OutboxJpaRepository jpaRepository, EventEnvelopeCodec codec) {
        this.jpaRepository = jpaRepository;
        this.codec = codec;
    }

    @Override
    public void append(DomainEvent event) {
        String payload = codec.write(event);
        if (payload.length() > OutboxJpaEntity.PAYLOAD_MAX_LENGTH) {
            throw new IllegalStateException("Event payload too long: eventId=" + event.eventId());
        }
        jpaRepository.save(new OutboxJpaEntity(event.eventId(), event.aggregateId(), event.type(), payload,
                event.occurredAt()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutboxMessage> pending(int limit) {
        return jpaRepository.findByPublishedAtIsNullOrderByOccurredAtAscIdAsc(Limit.of(limit)).stream()
                .map(OutboxJpaEntity::toMessage)
                .toList();
    }

    @Override
    @Transactional
    public void markPublished(List<UUID> eventIds, Instant publishedAt) {
        if (!eventIds.isEmpty()) {
            jpaRepository.markPublished(eventIds, publishedAt);
        }
    }
}
