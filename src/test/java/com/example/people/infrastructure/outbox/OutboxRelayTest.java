package com.example.people.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class OutboxRelayTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private static final int BATCH_SIZE = 3;

    private final OutboxStore store = mock(OutboxStore.class);
    private final EventPublisher publisher = mock(EventPublisher.class);
    private final OutboxRelay relay = new OutboxRelay(store, publisher, Clock.fixed(NOW, ZoneOffset.UTC),
            BATCH_SIZE);

    private final OutboxMessage first = message();
    private final OutboxMessage second = message();
    private final OutboxMessage third = message();

    @Test
    void sendsTheWholeBatchBeforeWaitingAndMarksItInOneWrite() {
        when(store.pending(BATCH_SIZE)).thenReturn(List.of(first, second));
        // nenhuma confirmação chega antes de o lote inteiro ser entregue
        List<CompletableFuture<Void>> sends = new ArrayList<>();
        when(publisher.publish(any())).thenAnswer(invocation -> {
            CompletableFuture<Void> send = new CompletableFuture<>();
            sends.add(send);
            if (sends.size() == 2) {
                sends.forEach(s -> s.complete(null));
            }
            return send;
        });

        relay.publishPending();

        verify(publisher).publish(first);
        verify(publisher).publish(second);
        verify(store).markPublished(List.of(first.eventId(), second.eventId()), NOW);
    }

    @Test
    void failureInTheMiddleMarksOnlyWhatCameBefore() {
        when(store.pending(BATCH_SIZE)).thenReturn(List.of(first, second, third));
        when(publisher.publish(first)).thenReturn(CompletableFuture.completedFuture(null));
        CompletableFuture<Void> secondSend = new CompletableFuture<>();
        when(publisher.publish(second)).thenReturn(secondSend);
        // a falha do segundo só chega depois de o lote inteiro ser entregue
        when(publisher.publish(third)).thenAnswer(invocation -> {
            secondSend.completeExceptionally(new EventPublishException("down", null));
            return CompletableFuture.completedFuture(null);
        });

        relay.publishPending();

        // o terceiro já foi entregue, mas fica pendente: volta na próxima rodada (ADR 0020)
        verify(publisher).publish(third);
        verify(store).markPublished(List.of(first.eventId()), NOW);
        verify(store, times(1)).pending(BATCH_SIZE);
    }

    @Test
    void stopsSendingAtASendThatAlreadyFailed() {
        // com o Kafka fora, cada envio fica preso até o max.block.ms: não insiste no resto do lote
        when(store.pending(BATCH_SIZE)).thenReturn(List.of(first, second, third));
        when(publisher.publish(first)).thenReturn(
                CompletableFuture.failedFuture(new EventPublishException("down", null)));

        relay.publishPending();

        verify(publisher, never()).publish(second);
        verify(publisher, never()).publish(third);
        verify(store, never()).markPublished(anyList(), any());
    }

    @Test
    void publisherThatThrowsCountsAsFailure() {
        when(store.pending(BATCH_SIZE)).thenReturn(List.of(first, second));
        when(publisher.publish(first)).thenThrow(new IllegalStateException("unexpected"));

        relay.publishPending();

        verify(publisher, never()).publish(second);
        verify(store, never()).markPublished(anyList(), any());
    }

    @Test
    void fullBatchReadsTheNextOneWithoutWaiting() {
        List<OutboxMessage> full = List.of(message(), message(), message());
        List<OutboxMessage> rest = List.of(message());
        when(store.pending(BATCH_SIZE)).thenReturn(full).thenReturn(rest);
        when(publisher.publish(any())).thenReturn(CompletableFuture.completedFuture(null));

        relay.publishPending();

        verify(store, times(2)).pending(BATCH_SIZE);
        verify(store).markPublished(full.stream().map(OutboxMessage::eventId).toList(), NOW);
        verify(store).markPublished(List.of(rest.get(0).eventId()), NOW);
    }

    @Test
    void stopsAfterTheBatchLimitPerRun() {
        when(store.pending(BATCH_SIZE)).thenAnswer(invocation ->
                IntStream.range(0, BATCH_SIZE).mapToObj(i -> message()).toList());
        when(publisher.publish(any())).thenReturn(CompletableFuture.completedFuture(null));

        relay.publishPending();

        verify(store, times(OutboxRelay.MAX_BATCHES_PER_RUN)).pending(BATCH_SIZE);
        assertThat(OutboxRelay.MAX_BATCHES_PER_RUN).isGreaterThan(1);
    }

    @Test
    void doesNothingWithoutPendingEvents() {
        when(store.pending(BATCH_SIZE)).thenReturn(List.of());

        relay.publishPending();

        verify(publisher, never()).publish(any());
        verify(store, never()).markPublished(anyList(), any());
    }

    private static OutboxMessage message() {
        return new OutboxMessage(UUID.randomUUID(), UUID.randomUUID(), "EmployeeCreatedEvent", "{}");
    }
}
