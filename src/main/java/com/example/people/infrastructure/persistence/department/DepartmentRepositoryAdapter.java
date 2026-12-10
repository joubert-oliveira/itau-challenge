package com.example.people.infrastructure.persistence.department;

import com.example.people.domain.department.CostCenterCode;
import com.example.people.domain.department.Department;
import com.example.people.domain.department.DepartmentErrors;
import com.example.people.domain.department.DepartmentName;
import com.example.people.domain.department.DepartmentRepository;
import com.example.people.infrastructure.persistence.ConstraintViolations;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/** Implementa o port {@link DepartmentRepository} com Spring Data JPA. */
@Component
class DepartmentRepositoryAdapter implements DepartmentRepository {

    /** Constraint da migration V1 → erro de domínio equivalente (ADR 0009). */
    private static final Map<String, Supplier<RuntimeException>> CONSTRAINT_ERRORS = Map.of(
            "uk_departments_name_key", DepartmentErrors::nameTaken,
            "uk_departments_cost_center_code", DepartmentErrors::costCenterTaken);

    private final DepartmentJpaRepository jpaRepository;

    DepartmentRepositoryAdapter(DepartmentJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(Department department) {
        try {
            // flush agora para a violação da constraint aparecer aqui, e não no commit
            jpaRepository.saveAndFlush(DepartmentJpaEntity.from(department));
        } catch (DataIntegrityViolationException e) {
            throw ConstraintViolations.translate(e, CONSTRAINT_ERRORS);
        }
    }

    @Override
    public Optional<Department> findById(UUID id) {
        return jpaRepository.findById(id).map(DepartmentJpaEntity::toDomain);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public Optional<Department> findByName(DepartmentName name) {
        return jpaRepository.findByNameKey(name.key()).map(DepartmentJpaEntity::toDomain);
    }

    @Override
    public boolean existsByName(DepartmentName name) {
        return jpaRepository.existsByNameKey(name.key());
    }

    @Override
    public boolean existsByCostCenterCode(CostCenterCode costCenterCode) {
        return jpaRepository.existsByCostCenterCode(costCenterCode.value());
    }
}
