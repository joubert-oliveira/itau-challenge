package com.example.people.application.position;

/** Dados de entrada para criar um cargo, ainda sem validação (o domínio valida). */
public record CreatePositionCommand(String title, String level) {
}
