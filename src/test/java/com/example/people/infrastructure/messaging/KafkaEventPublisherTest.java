package com.example.people.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.people.infrastructure.outbox.EventPublishException;
import com.example.people.infrastructure.outbox.OutboxMessage;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

class KafkaEventPublisherTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> template = mock(KafkaTemplate.class);
    private final KafkaEventPublisher publisher = new KafkaEventPublisher(template);

    private final OutboxMessage message =
            new OutboxMessage(UUID.randomUUID(), UUID.randomUUID(), "EmployeeCreatedEvent", "{}");

    @Test
    void sendsToEmployeeTopicKeyedByAggregate() {
        when(template.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));

        assertThat(publisher.publish(message)).succeedsWithin(Duration.ZERO);
        verify(template).send(eq("people.employee"), eq(message.aggregateId().toString()), eq("{}"));
    }

    @Test
    void doesNotWaitForTheBroker() {
        // o envio ainda não foi confirmado: o publicador devolve sem esperar (ADR 0020)
        CompletableFuture<SendResult<String, String>> send = new CompletableFuture<>();
        when(template.send(anyString(), anyString(), anyString())).thenReturn(send);

        CompletableFuture<Void> result = publisher.publish(message);

        assertThat(result).isNotDone();
        send.complete(null);
        assertThat(result).isCompleted();
    }

    @Test
    void failedSendBecomesPublishException() {
        when(template.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

        assertThat(publisher.publish(message)).failsWithin(Duration.ZERO)
                .withThrowableThat().havingCause()
                .isInstanceOf(EventPublishException.class)
                .withMessageContaining(message.eventId().toString());
    }

    @Test
    void sendThatThrowsBecomesFailedFuture() {
        when(template.send(anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException("producer closed"));

        assertThat(publisher.publish(message)).failsWithin(Duration.ZERO)
                .withThrowableThat().havingCause()
                .isInstanceOf(EventPublishException.class)
                .withMessageContaining(message.eventId().toString());
    }
}
