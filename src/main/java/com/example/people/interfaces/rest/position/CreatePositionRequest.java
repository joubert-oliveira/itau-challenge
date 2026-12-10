package com.example.people.interfaces.rest.position;

import com.example.people.application.position.CreatePositionCommand;

/** Corpo do POST /api/v1/positions. Sem validação aqui: o domínio valida (ADR 0009). */
public record CreatePositionRequest(String title, String level) {

    CreatePositionCommand toCommand() {
        return new CreatePositionCommand(title, level);
    }
}
