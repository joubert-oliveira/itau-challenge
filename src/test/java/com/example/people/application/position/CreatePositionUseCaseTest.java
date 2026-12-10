package com.example.people.application.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.people.domain.position.Position;
import com.example.people.domain.position.PositionErrors;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.shared.AlreadyExistsException;
import com.example.people.domain.shared.InvalidFieldException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CreatePositionUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    private final PositionRepository repository = mock(PositionRepository.class);
    private final CreatePositionUseCase useCase =
            new CreatePositionUseCase(repository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void createsAndSavesNormalizedPosition() {
        PositionResult result = useCase.execute(new CreatePositionCommand("  Analista ", "pleno"));

        ArgumentCaptor<Position> saved = ArgumentCaptor.forClass(Position.class);
        verify(repository).save(saved.capture());
        assertThat(result.id()).isEqualTo(saved.getValue().id());
        assertThat(result.title()).isEqualTo("Analista");
        assertThat(result.level()).isEqualTo("PLENO");
        assertThat(result.createdAt()).isEqualTo(NOW);
    }

    @Test
    void doesNotSaveWhenTitleAndLevelExist() {
        when(repository.existsByTitleAndLevel(any(), any())).thenReturn(true);

        assertThatThrownBy(() -> useCase.execute(new CreatePositionCommand("Analista", "PLENO")))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage(PositionErrors.alreadyExists().getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void doesNotSaveInvalidLevel() {
        assertThatThrownBy(() -> useCase.execute(new CreatePositionCommand("Analista", "TRAINEE")))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("level"));
        verify(repository, never()).save(any());
    }

    @Test
    void propagatesConstraintViolationFromRepository() {
        // corrida: a verificação passou, mas outra requisição gravou antes (ADR 0007)
        doThrow(PositionErrors.alreadyExists()).when(repository).save(any());

        assertThatThrownBy(() -> useCase.execute(new CreatePositionCommand("Analista", "PLENO")))
                .isInstanceOf(AlreadyExistsException.class);
    }
}
