package com.example.people.infrastructure.persistence.employee;

import com.example.people.domain.employee.Email;
import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeErrors;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.domain.shared.Page;
import com.example.people.domain.shared.PageRequest;
import com.example.people.infrastructure.persistence.ConstraintViolations;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

/** Implementa o port {@link EmployeeRepository} com Spring Data JPA. */
@Component
class EmployeeRepositoryAdapter implements EmployeeRepository {

    /** Constraint da migration V3 → erro de domínio equivalente (ADR 0009, ADR 0012). */
    private static final Map<String, Supplier<RuntimeException>> CONSTRAINT_ERRORS = Map.of(
            "uk_employees_email", EmployeeErrors::emailTaken,
            "fk_employees_department_id", EmployeeErrors::departmentNotFound,
            "fk_employees_position_id", EmployeeErrors::positionNotFound);

    /** Nome sem diferenciar maiúsculas e, no empate, id: a paginação fica estável. */
    private static final Sort ORDER = Sort.by("nameKey", "id");

    private final EmployeeJpaRepository jpaRepository;

    EmployeeRepositoryAdapter(EmployeeJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(Employee employee) {
        try {
            // flush agora para a violação da constraint aparecer aqui, e não no commit
            jpaRepository.saveAndFlush(EmployeeJpaEntity.from(employee));
        } catch (DataIntegrityViolationException e) {
            throw ConstraintViolations.translate(e, CONSTRAINT_ERRORS);
        }
    }

    @Override
    public Optional<Employee> findById(UUID id) {
        return jpaRepository.findById(id).map(EmployeeJpaEntity::toDomain);
    }

    @Override
    public Optional<Employee> findByIdForUpdate(UUID id) {
        return jpaRepository.findByIdForUpdate(id).map(EmployeeJpaEntity::toDomain);
    }

    @Override
    public void update(Employee employee) {
        EmployeeJpaEntity entity = EmployeeJpaEntity.from(employee);
        // linha já existe: merge em vez de INSERT
        entity.markNotNew();
        jpaRepository.saveAndFlush(entity);
    }

    @Override
    public boolean existsByEmail(Email email) {
        return jpaRepository.existsByEmail(email.value());
    }

    @Override
    public Page<Employee> find(UUID departmentId, EmployeeStatus status, PageRequest pageRequest) {
        var pageable = org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size(), ORDER);
        var found = jpaRepository.findAll(filter(departmentId, status), pageable);
        return new Page<>(found.map(EmployeeJpaEntity::toDomain).getContent(), pageRequest.page(),
                pageRequest.size(), found.getTotalElements());
    }

    private static Specification<EmployeeJpaEntity> filter(UUID departmentId, EmployeeStatus status) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (departmentId != null) {
                predicates.add(builder.equal(root.get("departmentId"), departmentId));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status.name()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
