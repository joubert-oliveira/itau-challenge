package com.example.people.infrastructure.outbox;

import java.util.concurrent.CompletableFuture;

/**
 * Publica um evento do outbox (spec, seção 3): Kafka no perfil {@code app},
 * Spring Events no {@code standalone}.
 */
public interface EventPublisher {

    /**
     * Entrega o evento ao destino sem esperar a confirmação, para o
     * publicador do outbox enviar o lote inteiro antes de esperar (ADR 0020).
     *
     * @return futuro concluído quando o destino aceita o evento, ou com falha
     *     ({@link EventPublishException}) quando não foi possível publicar;
     *     um erro já conhecido no envio volta como futuro com falha, não como
     *     exceção
     */
    CompletableFuture<Void> publish(OutboxMessage message);
}
