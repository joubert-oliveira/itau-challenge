package com.example.people.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.application.employee.EmployeeEventMessage;
import com.example.people.domain.employee.EmployeeCreatedEvent;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.domain.employee.EmployeeStatusChangedEvent;
import com.example.people.domain.shared.DomainEvent;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class EventEnvelopeCodecTest {

    private static final Instant OCCURRED = Instant.parse("2026-12-10T12:00:00Z");

    private final EventEnvelopeCodec codec = new EventEnvelopeCodec(JsonMapper.builder().build());

    private final EmployeeCreatedEvent created = new EmployeeCreatedEvent(UUID.randomUUID(), OCCURRED,
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), EmployeeStatus.ACTIVE);

    @Test
    void writesEnvelopeFromSpec() {
        String json = codec.write(created);

        assertThat((String) JsonPath.read(json, "$.eventId")).isEqualTo(created.eventId().toString());
        assertThat((String) JsonPath.read(json, "$.type")).isEqualTo("EmployeeCreatedEvent");
        assertThat((Integer) JsonPath.read(json, "$.version")).isEqualTo(1);
        assertThat((String) JsonPath.read(json, "$.occurredAt")).isEqualTo("2026-12-10T12:00:00Z");
        Map<String, Object> data = JsonPath.read(json, "$.data");
        assertThat(data).containsOnly(
                Map.entry("employeeId", created.employeeId().toString()),
                Map.entry("departmentId", created.departmentId().toString()),
                Map.entry("positionId", created.positionId().toString()),
                Map.entry("status", "ACTIVE"));
    }

    @Test
    void readsWhatItWrites() {
        EmployeeEventMessage message = codec.read(codec.write(created));

        assertThat(message).isEqualTo(new EmployeeEventMessage(created.eventId(), "EmployeeCreatedEvent", OCCURRED,
                created.employeeId(), null, "ACTIVE"));
    }

    @Test
    void writesStatusChangedDataFromSpec() {
        EmployeeStatusChangedEvent changed = new EmployeeStatusChangedEvent(UUID.randomUUID(), OCCURRED,
                UUID.randomUUID(), EmployeeStatus.ACTIVE, EmployeeStatus.INACTIVE);

        String json = codec.write(changed);

        assertThat((String) JsonPath.read(json, "$.type")).isEqualTo("EmployeeStatusChangedEvent");
        Map<String, Object> data = JsonPath.read(json, "$.data");
        assertThat(data).containsOnly(
                Map.entry("employeeId", changed.employeeId().toString()),
                Map.entry("previousStatus", "ACTIVE"),
                Map.entry("newStatus", "INACTIVE"));
        assertThat(codec.read(json)).isEqualTo(new EmployeeEventMessage(changed.eventId(),
                "EmployeeStatusChangedEvent", OCCURRED, changed.employeeId(), "ACTIVE", "INACTIVE"));
    }

    @Test
    void statusChangedWithoutPreviousStatusIsUnreadable() {
        String json = """
                { "eventId": "%s", "type": "EmployeeStatusChangedEvent", "version": 1,
                  "occurredAt": "2026-12-10T12:00:00Z",
                  "data": { "employeeId": "%s", "newStatus": "INACTIVE" } }
                """.formatted(UUID.randomUUID(), UUID.randomUUID());

        assertThatThrownBy(() -> codec.read(json)).isInstanceOf(InvalidEventException.class);
    }

    @Test
    void ignoresUnknownFields() {
        String json = """
                { "eventId": "%s", "type": "EmployeeCreatedEvent", "version": 1,
                  "occurredAt": "2026-12-10T12:00:00Z", "newField": true,
                  "data": { "employeeId": "%s", "status": "ACTIVE", "other": 1 } }
                """.formatted(created.eventId(), created.employeeId());

        assertThat(codec.read(json).employeeId()).isEqualTo(created.employeeId());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "not json",
        "{}",
        "{ \"eventId\": \"abc\", \"type\": \"EmployeeCreatedEvent\" }",
        "{ \"eventId\": \"5e4d3c2b-1a09-4f8e-9d7c-abcdef012345\", \"type\": \"Unknown\","
            + " \"occurredAt\": \"2026-12-10T12:00:00Z\", \"data\": { \"employeeId\": "
            + "\"5e4d3c2b-1a09-4f8e-9d7c-abcdef012345\", \"status\": \"ACTIVE\" } }",
        "{ \"eventId\": \"5e4d3c2b-1a09-4f8e-9d7c-abcdef012345\", \"type\": \"EmployeeCreatedEvent\","
            + " \"occurredAt\": \"2026-12-10T12:00:00Z\", \"data\": { \"status\": \"ACTIVE\" } }",
    })
    void rejectsUnreadablePayload(String payload) {
        assertThatThrownBy(() -> codec.read(payload)).isInstanceOf(InvalidEventException.class);
    }

    @Test
    void rejectsUnsupportedDomainEvent() {
        DomainEvent other = new DomainEvent() {
            @Override
            public UUID eventId() {
                return UUID.randomUUID();
            }

            @Override
            public String type() {
                return "OtherEvent";
            }

            @Override
            public UUID aggregateId() {
                return UUID.randomUUID();
            }

            @Override
            public Instant occurredAt() {
                return OCCURRED;
            }
        };

        assertThatThrownBy(() -> codec.write(other)).isInstanceOf(IllegalArgumentException.class);
    }
}
