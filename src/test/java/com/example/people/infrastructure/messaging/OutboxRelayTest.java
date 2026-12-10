package com.example.people.infrastructure.messaging;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.people.infrastructure.persistence.outbox.OutboxMessage;
import com.example.people.infrastructure.persistence.outbox.OutboxStore;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class OutboxRelayTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    private final OutboxStore store = mock(OutboxStore.class);
    private final EventPublisher publisher = mock(EventPublisher.class);
    private final OutboxRelay relay = new OutboxRelay(store, publisher, Clock.fixed(NOW, ZoneOffset.UTC), 100);

    private final OutboxMessage first = message();
    private final OutboxMessage second = message();
    private final OutboxMessage third = message();

    @Test
    void publishesInOrderAndMarksEach() {
        when(store.pending(100)).thenReturn(List.of(first, second));

        relay.publishPending();

        InOrder order = inOrder(publisher, store);
        order.verify(publisher).publish(first);
        order.verify(store).markPublished(first.eventId(), NOW);
        order.verify(publisher).publish(second);
        order.verify(store).markPublished(second.eventId(), NOW);
    }

    @Test
    void stopsAtFirstFailureToKeepOrder() {
        when(store.pending(100)).thenReturn(List.of(first, second, third));
        doThrow(new EventPublishException("down", null)).when(publisher).publish(second);

        relay.publishPending();

        verify(store).markPublished(first.eventId(), NOW);
        verify(store, never()).markPublished(second.eventId(), NOW);
        verify(publisher, never()).publish(third);
    }

    @Test
    void doesNothingWithoutPendingEvents() {
        when(store.pending(100)).thenReturn(List.of());

        relay.publishPending();

        verify(publisher, never()).publish(any());
    }

    private static OutboxMessage message() {
        return new OutboxMessage(UUID.randomUUID(), UUID.randomUUID(), "EmployeeCreatedEvent", "{}");
    }
}
