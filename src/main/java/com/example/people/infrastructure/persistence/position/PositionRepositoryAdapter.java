package com.example.people.infrastructure.persistence.position;

import com.example.people.domain.position.Position;
import com.example.people.domain.position.PositionErrors;
import com.example.people.domain.position.PositionLevel;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.position.PositionTitle;
import com.example.people.infrastructure.persistence.ConstraintViolations;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/** Implementa o port {@link PositionRepository} com Spring Data JPA. */
@Component
class PositionRepositoryAdapter implements PositionRepository {

    /** Constraint da migration V2 → erro de domínio equivalente (ADR 0009). */
    private static final Map<String, Supplier<RuntimeException>> CONSTRAINT_ERRORS = Map.of(
            "uk_positions_title_key_level", PositionErrors::alreadyExists);

    private final PositionJpaRepository jpaRepository;

    PositionRepositoryAdapter(PositionJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(Position position) {
        try {
            // flush agora para a violação da constraint aparecer aqui, e não no commit
            jpaRepository.saveAndFlush(PositionJpaEntity.from(position));
        } catch (DataIntegrityViolationException e) {
            throw ConstraintViolations.translate(e, CONSTRAINT_ERRORS);
        }
    }

    @Override
    public Optional<Position> findById(UUID id) {
        return jpaRepository.findById(id).map(PositionJpaEntity::toDomain);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public boolean existsByTitleAndLevel(PositionTitle title, PositionLevel level) {
        return jpaRepository.existsByTitleKeyAndLevel(title.key(), level.name());
    }
}
