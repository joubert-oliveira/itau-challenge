package com.example.people.application.department;

import com.example.people.domain.department.DepartmentErrors;
import com.example.people.domain.department.DepartmentRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Busca um departamento pelo id (spec: GET /api/v1/departments/{id}). */
@Service
public class GetDepartmentUseCase {

    private final DepartmentRepository repository;

    public GetDepartmentUseCase(DepartmentRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public DepartmentResult execute(UUID id) {
        return repository.findById(id)
                .map(DepartmentResult::from)
                .orElseThrow(DepartmentErrors::notFound);
    }
}
