package com.example.people.infrastructure.persistence.department;

import com.example.people.domain.department.CostCenterCode;
import com.example.people.domain.department.Department;
import com.example.people.domain.department.DepartmentName;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

/**
 * Linha da tabela {@code departments}. Separada da entidade de domínio (ADR 0001).
 *
 * <p>Implementa {@link Persistable} porque o id vem do domínio: sem isso o
 * Spring Data faria um SELECT antes de cada INSERT para decidir entre
 * inserir e atualizar.
 */
@Entity
@Table(name = "departments")
class DepartmentJpaEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(name = "name", nullable = false, length = DepartmentName.MAX_LENGTH)
    private String name;

    @Column(name = "name_key", nullable = false, length = DepartmentName.MAX_LENGTH)
    private String nameKey;

    @Column(name = "cost_center_code", nullable = false, length = CostCenterCode.MAX_LENGTH)
    private String costCenterCode;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Transient
    private boolean isNew = true;

    protected DepartmentJpaEntity() {
        // exigido pelo JPA
    }

    static DepartmentJpaEntity from(Department department) {
        DepartmentJpaEntity entity = new DepartmentJpaEntity();
        entity.id = department.id();
        entity.name = department.name().value();
        entity.nameKey = department.name().key();
        entity.costCenterCode = department.costCenterCode().value();
        entity.createdAt = department.createdAt();
        return entity;
    }

    Department toDomain() {
        return Department.restore(id, new DepartmentName(name), new CostCenterCode(costCenterCode), createdAt);
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        isNew = false;
    }
}
