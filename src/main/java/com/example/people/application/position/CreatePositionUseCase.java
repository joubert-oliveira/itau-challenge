package com.example.people.application.position;

import com.example.people.domain.position.Position;
import com.example.people.domain.position.PositionLevel;
import com.example.people.domain.position.PositionRepository;
import com.example.people.domain.position.PositionTitle;
import com.example.people.domain.position.PositionUniqueness;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cria um cargo (spec: POST /api/v1/positions). */
@Service
public class CreatePositionUseCase {

    private final PositionRepository repository;
    private final PositionUniqueness uniqueness;
    private final Clock clock;

    public CreatePositionUseCase(PositionRepository repository, Clock clock) {
        this.repository = repository;
        this.uniqueness = new PositionUniqueness(repository);
        this.clock = clock;
    }

    @Transactional
    public PositionResult execute(CreatePositionCommand command) {
        PositionTitle title = new PositionTitle(command.title());
        PositionLevel level = PositionLevel.of(command.level());

        uniqueness.ensureUnique(title, level);

        Position position = Position.create(title, level, clock);
        repository.save(position);
        return PositionResult.from(position);
    }
}
