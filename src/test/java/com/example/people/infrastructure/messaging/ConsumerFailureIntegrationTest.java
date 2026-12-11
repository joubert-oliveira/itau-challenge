package com.example.people.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import com.example.people.IntegrationTest;
import com.example.people.application.employee.RecordEmployeeHistoryUseCase;
import com.example.people.domain.employee.EmployeeCreatedEvent;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.infrastructure.envelope.EventEnvelopeCodec;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.kafka.KafkaContainer;

/**
 * Falha nos consumidores (ADR 0008, ADR 0014): 3 tentativas e DLQ; mensagem
 * ilegível vai direto para a DLQ. O consumidor de histórico é um mock, o
 * que dá a este teste contexto e containers próprios.
 */
@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class ConsumerFailureIntegrationTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @MockitoBean
    private RecordEmployeeHistoryUseCase recordHistory;

    @Autowired
    private KafkaTemplate<String, String> kafka;

    @Autowired
    private EventEnvelopeCodec codec;

    @Autowired
    private KafkaContainer kafkaContainer;

    @Test
    void failingConsumerSendsToDlqAfterThreeAttempts(CapturedOutput output) {
        UUID employeeId = UUID.randomUUID();
        EmployeeCreatedEvent event = new EmployeeCreatedEvent(UUID.randomUUID(), Instant.now(), employeeId,
                UUID.randomUUID(), UUID.randomUUID(), EmployeeStatus.ACTIVE);
        doThrow(new IllegalStateException("history down"))
                .when(recordHistory).execute(argThat(message -> message.eventId().equals(event.eventId())));

        kafka.send(KafkaTopics.EMPLOYEE, employeeId.toString(), codec.write(event));

        // spec, critério de aceite 11
        verify(recordHistory, timeout(TIMEOUT.toMillis()).times(3))
                .execute(argThat(message -> message.eventId().equals(event.eventId())));
        await().atMost(TIMEOUT).until(() -> dlqKeys().contains(employeeId.toString()));
        await().atMost(TIMEOUT).until(() -> output.getOut().contains("Employee event sent to DLQ"));
        assertThat(output.getOut()).contains(event.eventId().toString());
    }

    @Test
    void unreadableMessageGoesStraightToDlq() {
        String key = UUID.randomUUID().toString();

        kafka.send(KafkaTopics.EMPLOYEE, key, "not json");

        await().atMost(TIMEOUT).until(() -> dlqKeys().contains(key));
        verify(recordHistory, never()).execute(argThat(message -> message.employeeId().toString().equals(key)));
    }

    private List<String> dlqKeys() {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaContainer.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "dlq-check-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        List<String> keys = new ArrayList<>();
        try (KafkaConsumer<String, String> consumer =
                new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(KafkaTopics.EMPLOYEE_DLQ));
            for (ConsumerRecord<String, String> consumed : consumer.poll(Duration.ofSeconds(5))) {
                keys.add(consumed.key());
            }
        }
        return keys;
    }
}
