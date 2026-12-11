package com.example.people.infrastructure.messaging;

import com.example.people.infrastructure.outbox.EventPublishException;
import com.example.people.infrastructure.outbox.EventPublisher;
import com.example.people.infrastructure.outbox.OutboxMessage;
import java.util.concurrent.CompletableFuture;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Perfil {@code standalone}: publica como Spring Event. Os ouvintes são
 * {@code @Async}, então o evento conta como publicado ao ser entregue ao
 * executor; falha do consumidor só gera log (ADR 0008).
 */
@Component
@Profile("standalone")
class SpringEventPublisher implements EventPublisher {

    private final ApplicationEventPublisher publisher;

    SpringEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public CompletableFuture<Void> publish(OutboxMessage message) {
        try {
            publisher.publishEvent(new OutboxEventPublished(message.eventId(), message.payload()));
            return CompletableFuture.completedFuture(null);
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(
                    new EventPublishException("Could not publish eventId=" + message.eventId(), e));
        }
    }
}
