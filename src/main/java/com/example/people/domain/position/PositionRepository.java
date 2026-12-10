package com.example.people.domain.position;

import java.util.Optional;
import java.util.UUID;

/** Port de persistência de cargos. Implementado na infrastructure. */
public interface PositionRepository {

    /**
     * Grava o cargo.
     *
     * @throws com.example.people.domain.shared.AlreadyExistsException se a
     *     constraint de unicidade do banco for violada (ADR 0007)
     */
    void save(Position position);

    Optional<Position> findById(UUID id);

    boolean existsById(UUID id);

    boolean existsByTitleAndLevel(PositionTitle title, PositionLevel level);
}
