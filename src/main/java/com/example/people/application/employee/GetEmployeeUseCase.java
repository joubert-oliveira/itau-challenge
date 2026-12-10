package com.example.people.application.employee;

import com.example.people.domain.employee.EmployeeErrors;
import com.example.people.domain.employee.EmployeeRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Busca um colaborador pelo id, em qualquer situação (spec: GET /api/v1/employees/{id}). */
@Service
public class GetEmployeeUseCase {

    private final EmployeeRepository repository;

    public GetEmployeeUseCase(EmployeeRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public EmployeeResult execute(UUID id) {
        return repository.findById(id)
                .map(EmployeeResult::from)
                .orElseThrow(EmployeeErrors::notFound);
    }
}
