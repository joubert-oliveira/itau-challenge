package com.example.people.infrastructure.persistence.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.StandaloneTest;
import com.example.people.domain.position.Position;
import com.example.people.domain.position.PositionLevel;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.position.PositionTitle;
import com.example.people.domain.shared.AlreadyExistsException;
import java.time.Clock;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** O H2 escreve o nome da constraint de outro jeito; a tradução em 409 precisa valer igual. */
@StandaloneTest
class PositionRepositoryAdapterH2Test {

    private static final Clock CLOCK = Clock.systemUTC();

    @Autowired
    private PositionRepository repository;

    @Test
    void titleAndLevelConstraintBecomesAlreadyExists() {
        String title = "H2 " + UUID.randomUUID();
        repository.save(Position.create(new PositionTitle(title), PositionLevel.PLENO, CLOCK));
        Position sameTitleAndLevel = Position.create(new PositionTitle(title.toUpperCase()), PositionLevel.PLENO, CLOCK);

        assertThatThrownBy(() -> repository.save(sameTitleAndLevel))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("POSITION_ALREADY_EXISTS"));
    }
}
