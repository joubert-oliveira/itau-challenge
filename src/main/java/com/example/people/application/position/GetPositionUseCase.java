package com.example.people.application.position;

import com.example.people.domain.position.PositionErrors;
import com.example.people.domain.position.PositionRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Busca um cargo pelo id (spec: GET /api/v1/positions/{id}). */
@Service
public class GetPositionUseCase {

    private final PositionRepository repository;

    public GetPositionUseCase(PositionRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PositionResult execute(UUID id) {
        return repository.findById(id)
                .map(PositionResult::from)
                .orElseThrow(PositionErrors::notFound);
    }
}
