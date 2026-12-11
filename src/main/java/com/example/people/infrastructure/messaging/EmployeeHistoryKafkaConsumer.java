package com.example.people.infrastructure.messaging;

import com.example.people.application.employee.RecordEmployeeHistoryUseCase;
import com.example.people.infrastructure.envelope.EventEnvelopeCodec;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada do consumidor de histórico (spec, seção 3). A lógica está no caso de uso. */
@Component
@Profile("app")
public class EmployeeHistoryKafkaConsumer {

    private final EventEnvelopeCodec codec;
    private final RecordEmployeeHistoryUseCase recordHistory;

    public EmployeeHistoryKafkaConsumer(EventEnvelopeCodec codec, RecordEmployeeHistoryUseCase recordHistory) {
        this.codec = codec;
        this.recordHistory = recordHistory;
    }

    @KafkaListener(topics = KafkaTopics.EMPLOYEE, groupId = KafkaTopics.HISTORY_GROUP)
    public void consume(String payload) {
        recordHistory.execute(codec.read(payload));
    }
}
