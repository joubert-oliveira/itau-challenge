package com.example.people.domain.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.people.domain.shared.AlreadyExistsException;
import org.junit.jupiter.api.Test;

class PositionUniquenessTest {

    private final PositionRepository repository = mock(PositionRepository.class);
    private final PositionUniqueness uniqueness = new PositionUniqueness(repository);

    private final PositionTitle title = new PositionTitle("Analista");

    @Test
    void passesWhenTitleAndLevelAreFree() {
        assertThatCode(() -> uniqueness.ensureUnique(title, PositionLevel.PLENO)).doesNotThrowAnyException();
    }

    @Test
    void rejectsSameTitleAndLevel() {
        when(repository.existsByTitleAndLevel(title, PositionLevel.PLENO)).thenReturn(true);

        assertThatThrownBy(() -> uniqueness.ensureUnique(title, PositionLevel.PLENO))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("POSITION_ALREADY_EXISTS"));
    }

    @Test
    void sameTitleWithOtherLevelIsFree() {
        when(repository.existsByTitleAndLevel(title, PositionLevel.PLENO)).thenReturn(true);

        assertThatCode(() -> uniqueness.ensureUnique(title, PositionLevel.SENIOR)).doesNotThrowAnyException();
    }
}
