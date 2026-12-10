package com.example.people.application.position;

import com.example.people.domain.position.Position;
import java.time.Instant;
import java.util.UUID;

/** Cargo devolvido pelos casos de uso. Nunca expõe a entidade de domínio. */
public record PositionResult(UUID id, String title, String level, Instant createdAt) {

    static PositionResult from(Position position) {
        return new PositionResult(
                position.id(),
                position.title().value(),
                position.level().name(),
                position.createdAt());
    }
}
