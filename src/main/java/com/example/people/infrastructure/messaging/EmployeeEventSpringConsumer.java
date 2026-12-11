package com.example.people.infrastructure.messaging;

import com.example.people.application.employee.EmployeeEventMessage;
import com.example.people.application.employee.LogEmployeeEventUseCase;
import com.example.people.application.employee.RecordEmployeeHistoryUseCase;
import com.example.people.infrastructure.envelope.EventEnvelopeCodec;
import com.example.people.infrastructure.envelope.InvalidEventException;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Perfil {@code standalone}: os dois consumidores recebem o evento por
 * Spring Events, fora da thread do publicador. Falha só gera log de erro,
 * sem nova tentativa (ADR 0008); a falha de um não impede o outro.
 */
@Component
@Profile("standalone")
public class EmployeeEventSpringConsumer {

    private static final Logger LOG = LoggerFactory.getLogger(EmployeeEventSpringConsumer.class);

    private final EventEnvelopeCodec codec;
    private final LogEmployeeEventUseCase logEvent;
    private final RecordEmployeeHistoryUseCase recordHistory;

    public EmployeeEventSpringConsumer(EventEnvelopeCodec codec, LogEmployeeEventUseCase logEvent,
            RecordEmployeeHistoryUseCase recordHistory) {
        this.codec = codec;
        this.logEvent = logEvent;
        this.recordHistory = recordHistory;
    }

    @Async
    @EventListener
    public void on(OutboxEventPublished published) {
        EmployeeEventMessage event;
        try {
            event = codec.read(published.payload());
        } catch (InvalidEventException e) {
            LOG.error("Unreadable employee event ignored: eventId={}", published.eventId());
            return;
        }
        run(KafkaTopics.AUDIT_LOG_GROUP, logEvent::execute, event);
        run(KafkaTopics.HISTORY_GROUP, recordHistory::execute, event);
    }

    private static void run(String consumer, Consumer<EmployeeEventMessage> action, EmployeeEventMessage event) {
        try {
            action.accept(event);
        } catch (RuntimeException e) {
            LOG.error("Employee event consumer failed: consumer={}, eventId={}, type={}, employeeId={}, error={}",
                    consumer, event.eventId(), event.type(), event.employeeId(), e.getClass().getSimpleName());
        }
    }
}
