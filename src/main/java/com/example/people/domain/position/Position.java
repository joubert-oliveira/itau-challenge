package com.example.people.domain.position;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Cargo. Nasce válido: título e nível já validados. */
public final class Position {

    private final UUID id;
    private final PositionTitle title;
    private final PositionLevel level;
    private final Instant createdAt;

    private Position(UUID id, PositionTitle title, PositionLevel level, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = Objects.requireNonNull(title, "title");
        this.level = Objects.requireNonNull(level, "level");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    /** Cria um cargo novo, com id gerado e data de criação do {@code clock}. */
    public static Position create(PositionTitle title, PositionLevel level, Clock clock) {
        return new Position(UUID.randomUUID(), title, level, Instant.now(clock));
    }

    /** Reconstrói um cargo já existente (ex.: lido do banco). */
    public static Position restore(UUID id, PositionTitle title, PositionLevel level, Instant createdAt) {
        return new Position(id, title, level, createdAt);
    }

    public UUID id() {
        return id;
    }

    public PositionTitle title() {
        return title;
    }

    public PositionLevel level() {
        return level;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
