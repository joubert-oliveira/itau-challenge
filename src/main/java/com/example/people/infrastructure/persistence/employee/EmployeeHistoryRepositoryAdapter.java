package com.example.people.infrastructure.persistence.employee;

import com.example.people.domain.employee.EmployeeHistoryEntry;
import com.example.people.domain.employee.EmployeeHistoryRepository;
import com.example.people.infrastructure.persistence.ConstraintViolations;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/** Implementa o port {@link EmployeeHistoryRepository} com Spring Data JPA. */
@Component
class EmployeeHistoryRepositoryAdapter implements EmployeeHistoryRepository {

    /** Constraint da migration V5 que torna o consumidor idempotente. */
    static final String EVENT_ID_CONSTRAINT = "uk_employee_events_event_id";

    private final EmployeeEventJpaRepository jpaRepository;

    EmployeeHistoryRepositoryAdapter(EmployeeEventJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public boolean existsByEventId(UUID eventId) {
        return jpaRepository.existsByEventId(eventId);
    }

    @Override
    public boolean addIfAbsent(EmployeeHistoryEntry entry) {
        try {
            // flush agora para a violação da constraint aparecer aqui, e não no commit
            jpaRepository.saveAndFlush(EmployeeEventJpaEntity.from(entry));
            return true;
        } catch (DataIntegrityViolationException e) {
            if (ConstraintViolations.violates(e, EVENT_ID_CONSTRAINT)) {
                return false;
            }
            throw ConstraintViolations.translate(e, Map.of());
        }
    }
}
