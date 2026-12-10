package com.example.people.interfaces.rest.position;

import com.example.people.application.position.PositionResult;
import java.time.Instant;
import java.util.UUID;

/** Cargo na resposta da API (spec, seção 2). */
public record PositionResponse(UUID id, String title, String level, Instant createdAt) {

    static PositionResponse from(PositionResult result) {
        return new PositionResponse(result.id(), result.title(), result.level(), result.createdAt());
    }
}
