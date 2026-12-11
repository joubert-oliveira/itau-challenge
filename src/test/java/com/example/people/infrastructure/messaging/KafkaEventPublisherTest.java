package com.example.people.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.people.infrastructure.outbox.EventPublishException;
import com.example.people.infrastructure.outbox.OutboxMessage;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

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

        assertThatCode(() -> publisher.publish(message)).doesNotThrowAnyException();
        verify(template).send(eq("people.employee"), eq(message.aggregateId().toString()), eq("{}"));
    }

    @Test
    void failedSendBecomesPublishException() {
        when(template.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

        assertThatThrownBy(() -> publisher.publish(message))
                .isInstanceOf(EventPublishException.class)
                .hasMessageContaining(message.eventId().toString());
    }
}
