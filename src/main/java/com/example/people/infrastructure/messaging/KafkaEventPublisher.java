package com.example.people.infrastructure.messaging;

import com.example.people.infrastructure.outbox.EventPublishException;
import com.example.people.infrastructure.outbox.EventPublisher;
import com.example.people.infrastructure.outbox.OutboxMessage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Perfil {@code app}: publica no tópico {@code people.employee} com chave
 * = employeeId, para manter a ordem por colaborador. Espera a confirmação do
 * Kafka antes de devolver.
 */
@Component
@Profile("app")
class KafkaEventPublisher implements EventPublisher {

    private static final long SEND_TIMEOUT_SECONDS = 15;

    private final KafkaTemplate<String, String> template;

    KafkaEventPublisher(KafkaTemplate<String, String> template) {
        this.template = template;
    }

    @Override
    public void publish(OutboxMessage message) {
        try {
            template.send(KafkaTopics.EMPLOYEE, message.aggregateId().toString(), message.payload())
                    .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EventPublishException("Interrupted while publishing eventId=" + message.eventId(), e);
        } catch (ExecutionException | TimeoutException | RuntimeException e) {
            throw new EventPublishException("Could not publish eventId=" + message.eventId(), e);
        }
    }
}
