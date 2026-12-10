package com.example.people.domain.position;

import java.util.Objects;

/**
 * Serviço de domínio: verifica antes de criar se o par título + nível já
 * existe. A constraint do banco cobre requisições simultâneas (ADR 0007).
 */
public final class PositionUniqueness {

    private final PositionRepository repository;

    public PositionUniqueness(PositionRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    /** @throws com.example.people.domain.shared.AlreadyExistsException se título e nível já existem */
    public void ensureUnique(PositionTitle title, PositionLevel level) {
        if (repository.existsByTitleAndLevel(title, level)) {
            throw PositionErrors.alreadyExists();
        }
    }
}
