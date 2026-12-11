package com.example.people.infrastructure.messaging;

import com.example.people.infrastructure.outbox.EventPublishException;
import com.example.people.infrastructure.outbox.EventPublisher;
import com.example.people.infrastructure.outbox.OutboxMessage;
import java.util.concurrent.CompletableFuture;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Perfil {@code app}: publica no tópico {@code people.employee} com chave
 * = employeeId, para manter a ordem por colaborador. Não espera a
 * confirmação do Kafka: devolve o futuro do envio, e o publicador do outbox
 * espera o lote inteiro (ADR 0020).
 */
@Component
@Profile("app")
class KafkaEventPublisher implements EventPublisher {

    private final KafkaTemplate<String, String> template;

    KafkaEventPublisher(KafkaTemplate<String, String> template) {
        this.template = template;
    }

    @Override
    public CompletableFuture<Void> publish(OutboxMessage message) {
        try {
            return template.send(KafkaTopics.EMPLOYEE, message.aggregateId().toString(), message.payload())
                    .handle((result, error) -> {
                        if (error != null) {
                            throw failure(message, error);
                        }
                        return null;
                    });
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(failure(message, e));
        }
    }

    private static EventPublishException failure(OutboxMessage message, Throwable cause) {
        return new EventPublishException("Could not publish eventId=" + message.eventId(), cause);
    }
}
