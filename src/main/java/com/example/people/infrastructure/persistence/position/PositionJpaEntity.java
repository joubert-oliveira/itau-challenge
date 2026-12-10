package com.example.people.infrastructure.persistence.position;

import com.example.people.domain.position.Position;
import com.example.people.domain.position.PositionLevel;
import com.example.people.domain.position.PositionTitle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

/**
 * Linha da tabela {@code positions}. Separada da entidade de domínio (ADR 0001).
 *
 * <p>Implementa {@link Persistable} porque o id vem do domínio: sem isso o
 * Spring Data faria um SELECT antes de cada INSERT.
 */
@Entity
@Table(name = "positions")
class PositionJpaEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(name = "title", nullable = false, length = PositionTitle.MAX_LENGTH)
    private String title;

    @Column(name = "title_key", nullable = false, length = PositionTitle.MAX_LENGTH)
    private String titleKey;

    @Column(name = "level", nullable = false, length = PositionLevel.MAX_LENGTH)
    private String level;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Transient
    private boolean isNew = true;

    protected PositionJpaEntity() {
        // exigido pelo JPA
    }

    static PositionJpaEntity from(Position position) {
        PositionJpaEntity entity = new PositionJpaEntity();
        entity.id = position.id();
        entity.title = position.title().value();
        entity.titleKey = position.title().key();
        entity.level = position.level().name();
        entity.createdAt = position.createdAt();
        return entity;
    }

    Position toDomain() {
        return Position.restore(id, new PositionTitle(title), PositionLevel.of(level), createdAt);
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        isNew = false;
    }
}
