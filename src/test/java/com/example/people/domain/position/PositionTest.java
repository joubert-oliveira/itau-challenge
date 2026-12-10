package com.example.people.domain.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PositionTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    void createGeneratesIdAndUsesClock() {
        Position position = Position.create(new PositionTitle("Analista"), PositionLevel.PLENO, CLOCK);

        assertThat(position.id()).isNotNull();
        assertThat(position.title().value()).isEqualTo("Analista");
        assertThat(position.level()).isEqualTo(PositionLevel.PLENO);
        assertThat(position.createdAt()).isEqualTo(NOW);
    }

    @Test
    void eachCreatedPositionHasItsOwnId() {
        Position first = Position.create(new PositionTitle("Analista"), PositionLevel.JUNIOR, CLOCK);
        Position second = Position.create(new PositionTitle("Analista"), PositionLevel.PLENO, CLOCK);

        assertThat(first.id()).isNotEqualTo(second.id());
    }

    @Test
    void restoreKeepsGivenValues() {
        UUID id = UUID.randomUUID();

        Position position = Position.restore(id, new PositionTitle("Analista"), PositionLevel.SENIOR, NOW);

        assertThat(position.id()).isEqualTo(id);
        assertThat(position.level()).isEqualTo(PositionLevel.SENIOR);
        assertThat(position.createdAt()).isEqualTo(NOW);
    }

    @Test
    void rejectsMissingParts() {
        assertThatNullPointerException()
                .isThrownBy(() -> Position.create(new PositionTitle("Analista"), null, CLOCK));
        assertThatNullPointerException()
                .isThrownBy(() -> Position.restore(null, new PositionTitle("Analista"), PositionLevel.PLENO, NOW));
    }
}
