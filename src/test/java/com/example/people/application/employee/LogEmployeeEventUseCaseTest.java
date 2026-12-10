package com.example.people.application.employee;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class LogEmployeeEventUseCaseTest {

    @Test
    void logsIdsAndType(CapturedOutput output) {
        EmployeeEventMessage event = new EmployeeEventMessage(UUID.randomUUID(), "EmployeeCreatedEvent",
                Instant.parse("2026-12-10T12:00:00Z"), UUID.randomUUID(), null, "ACTIVE");

        new LogEmployeeEventUseCase().execute(event);

        assertThat(output.getOut()).contains("Employee event received", event.eventId().toString(),
                "EmployeeCreatedEvent", event.employeeId().toString());
    }
}
