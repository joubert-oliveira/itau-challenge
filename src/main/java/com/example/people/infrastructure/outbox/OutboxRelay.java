package com.example.people.infrastructure.outbox;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Publicador agendado do outbox (spec, seção 3; ADRs 0014 e 0020): lê os
 * pendentes em ordem, entrega o lote inteiro ao destino e só depois espera as
 * confirmações, na ordem do lote. Marca como publicado, numa escrita só, o
 * que veio antes da primeira falha; o resto fica para a próxima rodada.
 *
 * <p>Com lote cheio, lê o próximo na hora, sem esperar o intervalo, até
 * {@link #MAX_BATCHES_PER_RUN} lotes por execução.
 *
 * <p>{@code people.outbox.relay.enabled=false} desliga o publicador (testes
 * que precisam ver o outbox parado).
 */
@Component
@ConditionalOnProperty(name = "people.outbox.relay.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelay {

    /** Limite de lotes por execução, para o desligamento da aplicação não esperar uma fila inteira. */
    static final int MAX_BATCHES_PER_RUN = 50;

    /** Folga sobre o {@code delivery.timeout.ms} do produtor (10 s, ADR 0014). */
    private static final long CONFIRMATION_TIMEOUT_SECONDS = 15;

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
        for (int run = 0; run < MAX_BATCHES_PER_RUN; run++) {
            List<OutboxMessage> batch = store.pending(batchSize);
            if (batch.isEmpty()) {
                return;
            }
            int published = publish(batch);
            if (published > 0) {
                store.markPublished(batch.subList(0, published).stream().map(OutboxMessage::eventId).toList(),
                        Instant.now(clock));
            }
            if (published < batch.size() || batch.size() < batchSize) {
                return;
            }
        }
    }

    /** Publica o lote e devolve quantos eventos, a partir do primeiro, o destino confirmou. */
    private int publish(List<OutboxMessage> batch) {
        List<CompletableFuture<Void>> sends = send(batch);
        for (int i = 0; i < sends.size(); i++) {
            OutboxMessage message = batch.get(i);
            try {
                sends.get(i).get(CONFIRMATION_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logFailure(message, e);
                return i;
            } catch (ExecutionException e) {
                logFailure(message, e.getCause());
                return i;
            } catch (TimeoutException | RuntimeException e) {
                logFailure(message, e);
                return i;
            }
        }
        return sends.size();
    }

    /**
     * Entrega os eventos sem esperar a confirmação. Para no primeiro envio que
     * já volta com falha: com o Kafka fora, cada envio fica preso até o
     * {@code max.block.ms}, e continuar multiplicaria a espera pelo lote.
     */
    private List<CompletableFuture<Void>> send(List<OutboxMessage> batch) {
        List<CompletableFuture<Void>> sends = new ArrayList<>(batch.size());
        for (OutboxMessage message : batch) {
            CompletableFuture<Void> send;
            try {
                send = publisher.publish(message);
            } catch (RuntimeException e) {
                send = CompletableFuture.failedFuture(e);
            }
            sends.add(send);
            if (send.isCompletedExceptionally()) {
                break;
            }
        }
        return sends;
    }

    private static void logFailure(OutboxMessage message, Throwable error) {
        Throwable cause = error instanceof EventPublishException && error.getCause() != null
                ? error.getCause() : error;
        LOG.warn("Outbox publish failed, will retry: eventId={}, type={}, error={}",
                message.eventId(), message.eventType(), cause.getClass().getSimpleName());
    }
}
