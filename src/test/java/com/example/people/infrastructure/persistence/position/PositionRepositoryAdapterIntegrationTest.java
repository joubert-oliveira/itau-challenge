package com.example.people.infrastructure.persistence.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.IntegrationTest;
import com.example.people.domain.position.Position;
import com.example.people.domain.position.PositionLevel;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.position.PositionTitle;
import com.example.people.domain.shared.AlreadyExistsException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Adapter contra o PostgreSQL real: mapeamento, busca sem diferenciar
 * maiúsculas e tradução da constraint em 409 (ADR 0007 e 0009).
 */
@IntegrationTest
class PositionRepositoryAdapterIntegrationTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC);

    @Autowired
    private PositionRepository repository;

    @Test
    void savesAndFindsById() {
        Position position = newPosition(uniqueTitle(), PositionLevel.SENIOR);

        repository.save(position);

        assertThat(repository.findById(position.id())).hasValueSatisfying(found -> {
            assertThat(found.title()).isEqualTo(position.title());
            assertThat(found.level()).isEqualTo(PositionLevel.SENIOR);
            assertThat(found.createdAt()).isEqualTo(position.createdAt());
        });
    }

    @Test
    void findsNothingForUnknownId() {
        assertThat(repository.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void existsByTitleAndLevelIgnoresTitleCase() {
        String title = uniqueTitle();
        repository.save(newPosition(title, PositionLevel.PLENO));

        assertThat(repository.existsByTitleAndLevel(new PositionTitle(title.toUpperCase()), PositionLevel.PLENO))
                .isTrue();
        assertThat(repository.existsByTitleAndLevel(new PositionTitle(title), PositionLevel.JUNIOR)).isFalse();
    }

    @Test
    void sameTitleInOtherLevelIsAllowed() {
        String title = uniqueTitle();
        repository.save(newPosition(title, PositionLevel.JUNIOR));

        assertThatCode(() -> repository.save(newPosition(title, PositionLevel.PLENO))).doesNotThrowAnyException();
    }

    @Test
    void titleAndLevelConstraintBecomesAlreadyExists() {
        String title = uniqueTitle();
        repository.save(newPosition(title, PositionLevel.PLENO));

        // simula a corrida: grava direto, sem passar pela verificação do domínio
        Position sameTitleOtherCase = newPosition(title.toUpperCase(), PositionLevel.PLENO);

        assertThatThrownBy(() -> repository.save(sameTitleOtherCase))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("POSITION_ALREADY_EXISTS"));
    }

    private static Position newPosition(String title, PositionLevel level) {
        return Position.create(new PositionTitle(title), level, CLOCK);
    }

    private static String uniqueTitle() {
        return "Cargo " + UUID.randomUUID();
    }
}
