package com.example.people.infrastructure.messaging;

import com.example.people.application.employee.LogEmployeeEventUseCase;
import com.example.people.infrastructure.envelope.EventEnvelopeCodec;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada do consumidor de log (spec, seção 3). A lógica está no caso de uso. */
@Component
@Profile("app")
public class AuditLogKafkaConsumer {

    private final EventEnvelopeCodec codec;
    private final LogEmployeeEventUseCase logEvent;

    public AuditLogKafkaConsumer(EventEnvelopeCodec codec, LogEmployeeEventUseCase logEvent) {
        this.codec = codec;
        this.logEvent = logEvent;
    }

    @KafkaListener(topics = KafkaTopics.EMPLOYEE, groupId = KafkaTopics.AUDIT_LOG_GROUP)
    public void consume(String payload) {
        logEvent.execute(codec.read(payload));
    }
}
