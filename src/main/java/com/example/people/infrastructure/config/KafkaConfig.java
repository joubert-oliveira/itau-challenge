package com.example.people.infrastructure.config;

import com.example.people.application.employee.EmployeeEventMessage;
import com.example.people.domain.shared.InvalidFieldException;
import com.example.people.infrastructure.messaging.EventEnvelopeCodec;
import com.example.people.infrastructure.messaging.InvalidEventException;
import com.example.people.infrastructure.messaging.KafkaTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Perfil {@code app}: tópicos e tratamento de falha dos consumidores
 * (ADR 0008, ADR 0014). Três tentativas no total, com espera fixa; depois,
 * {@code people.employee.dlq} com a mesma chave. Mensagem ilegível vai
 * direto para a DLQ.
 */
@Configuration(proxyBeanMethods = false)
@Profile("app")
public class KafkaConfig {

    static final int PARTITIONS = 3;
    /** Tentativas além da primeira: 3 no total (spec, seção 3). */
    static final long RETRIES = 2;

    private static final Logger LOG = LoggerFactory.getLogger(KafkaConfig.class);

    @Bean
    NewTopic employeeTopic() {
        return TopicBuilder.name(KafkaTopics.EMPLOYEE).partitions(PARTITIONS).build();
    }

    @Bean
    NewTopic employeeDlqTopic() {
        return TopicBuilder.name(KafkaTopics.EMPLOYEE_DLQ).partitions(PARTITIONS).build();
    }

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> template, EventEnvelopeCodec codec,
            @Value("${people.kafka.retry-interval-ms:1000}") long retryIntervalMs) {
        // partição negativa: o Kafka escolhe pela chave (employeeId), como no tópico principal
        DeadLetterPublishingRecoverer dlq = new DeadLetterPublishingRecoverer(template,
                (consumed, exception) -> new TopicPartition(KafkaTopics.EMPLOYEE_DLQ, -1));
        DefaultErrorHandler handler = new DefaultErrorHandler((consumed, exception) -> {
            logDeadLetter(consumed, exception, codec);
            dlq.accept(consumed, exception);
        }, new FixedBackOff(retryIntervalMs, RETRIES));
        handler.addNotRetryableExceptions(InvalidEventException.class, InvalidFieldException.class);
        return handler;
    }

    /** Só ids, tipo e a classe do erro (ADR 0005). */
    private static void logDeadLetter(ConsumerRecord<?, ?> consumed, Exception exception, EventEnvelopeCodec codec) {
        String eventId = "unknown";
        String type = "unknown";
        if (consumed.value() instanceof String payload) {
            try {
                EmployeeEventMessage event = codec.read(payload);
                eventId = event.eventId().toString();
                type = event.type();
            } catch (InvalidEventException e) {
                // mensagem ilegível: segue sem eventId
            }
        }
        Throwable cause = exception.getCause() == null ? exception : exception.getCause();
        LOG.error("Employee event sent to DLQ: eventId={}, type={}, employeeId={}, topic={}, offset={}, error={}",
                eventId, type, consumed.key(), consumed.topic(), consumed.offset(),
                cause.getClass().getSimpleName());
    }
}
