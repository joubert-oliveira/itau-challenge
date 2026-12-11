package com.example.people.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.example.people.application.employee.EmployeeEventMessage;
import com.example.people.application.employee.LogEmployeeEventUseCase;
import com.example.people.application.employee.RecordEmployeeHistoryUseCase;
import com.example.people.domain.employee.EmployeeCreatedEvent;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.infrastructure.envelope.EventEnvelopeCodec;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(OutputCaptureExtension.class)
class EmployeeEventSpringConsumerTest {

    private final EventEnvelopeCodec codec = new EventEnvelopeCodec(JsonMapper.builder().build());
    private final LogEmployeeEventUseCase logEvent = mock(LogEmployeeEventUseCase.class);
    private final RecordEmployeeHistoryUseCase recordHistory = mock(RecordEmployeeHistoryUseCase.class);
    private final EmployeeEventSpringConsumer consumer =
            new EmployeeEventSpringConsumer(codec, logEvent, recordHistory);

    private final EmployeeCreatedEvent created = new EmployeeCreatedEvent(UUID.randomUUID(),
            Instant.parse("2026-12-10T12:00:00Z"), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            EmployeeStatus.ACTIVE);

    @Test
    void deliversToBothConsumers() {
        consumer.on(new OutboxEventPublished(created.eventId(), codec.write(created)));

        verify(logEvent).execute(any(EmployeeEventMessage.class));
        verify(recordHistory).execute(any(EmployeeEventMessage.class));
    }

    @Test
    void failureOfOneConsumerIsLoggedAndDoesNotStopTheOther(CapturedOutput output) {
        doThrow(new IllegalStateException("db down")).when(logEvent).execute(any());

        consumer.on(new OutboxEventPublished(created.eventId(), codec.write(created)));

        verify(recordHistory).execute(any(EmployeeEventMessage.class));
        assertThat(output.getAll()).contains("Employee event consumer failed", created.eventId().toString(),
                "IllegalStateException");
    }

    @Test
    void unreadableEventIsLoggedAndSkipped(CapturedOutput output) {
        UUID eventId = UUID.randomUUID();

        consumer.on(new OutboxEventPublished(eventId, "not json"));

        verifyNoInteractions(logEvent, recordHistory);
        assertThat(output.getAll()).contains("Unreadable employee event ignored", eventId.toString());
    }
}
