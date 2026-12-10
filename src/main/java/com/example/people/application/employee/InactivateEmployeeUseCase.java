package com.example.people.application.employee;

import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeErrors;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.employee.EmployeeStatusChangedEvent;
import com.example.people.domain.shared.EventOutbox;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inativa um colaborador (spec: DELETE /api/v1/employees/{id}; ADR 0004).
 * Se o status mudou, grava o {@link EmployeeStatusChangedEvent} no outbox,
 * na mesma transação. A linha é lida com trava: dois pedidos simultâneos
 * geram um evento só (ADR 0015).
 */
@Service
public class InactivateEmployeeUseCase {

    private final EmployeeRepository repository;
    private final EventOutbox outbox;
    private final Clock clock;

    public InactivateEmployeeUseCase(EmployeeRepository repository, EventOutbox outbox, Clock clock) {
        this.repository = repository;
        this.outbox = outbox;
        this.clock = clock;
    }

    @Transactional
    public void execute(UUID id) {
        Employee employee = repository.findByIdForUpdate(id).orElseThrow(EmployeeErrors::notFound);
        employee.inactivate().ifPresent(inactive -> {
            repository.update(inactive);
            outbox.append(EmployeeStatusChangedEvent.of(employee, inactive, clock));
        });
    }
}
