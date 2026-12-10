package com.example.people.application.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.people.domain.position.Position;
import com.example.people.domain.position.PositionLevel;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.position.PositionTitle;
import com.example.people.domain.shared.NotFoundException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GetPositionUseCaseTest {

    private final PositionRepository repository = mock(PositionRepository.class);
    private final GetPositionUseCase useCase = new GetPositionUseCase(repository);

    @Test
    void returnsExistingPosition() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-12-10T12:00:00Z");
        when(repository.findById(id)).thenReturn(Optional.of(
                Position.restore(id, new PositionTitle("Analista"), PositionLevel.PLENO, createdAt)));

        assertThat(useCase.execute(id)).isEqualTo(new PositionResult(id, "Analista", "PLENO", createdAt));
    }

    @Test
    void failsWhenPositionDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(id))
                .isInstanceOfSatisfying(NotFoundException.class,
                        e -> assertThat(e.code()).isEqualTo("POSITION_NOT_FOUND"));
    }
}
