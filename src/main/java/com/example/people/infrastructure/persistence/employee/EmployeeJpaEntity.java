package com.example.people.infrastructure.persistence.employee;

import com.example.people.domain.employee.Email;
import com.example.people.domain.employee.Employee;
import com.example.people.domain.employee.EmployeeName;
import com.example.people.domain.employee.EmployeeStatus;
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
 * Linha da tabela {@code employees}. Separada da entidade de domínio (ADR 0001).
 *
 * <p>Implementa {@link Persistable} porque o id vem do domínio: sem isso o
 * Spring Data faria um SELECT antes de cada INSERT.
 */
@Entity
@Table(name = "employees")
class EmployeeJpaEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(name = "name", nullable = false, length = EmployeeName.MAX_LENGTH)
    private String name;

    @Column(name = "name_key", nullable = false, length = EmployeeName.MAX_LENGTH)
    private String nameKey;

    @Column(name = "email", nullable = false, length = Email.MAX_LENGTH)
    private String email;

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    @Column(name = "position_id", nullable = false)
    private UUID positionId;

    @Column(name = "status", nullable = false, length = EmployeeStatus.MAX_LENGTH)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Transient
    private boolean isNew = true;

    protected EmployeeJpaEntity() {
        // exigido pelo JPA
    }

    static EmployeeJpaEntity from(Employee employee) {
        EmployeeJpaEntity entity = new EmployeeJpaEntity();
        entity.id = employee.id();
        entity.name = employee.name().value();
        entity.nameKey = employee.name().key();
        entity.email = employee.email().value();
        entity.departmentId = employee.departmentId();
        entity.positionId = employee.positionId();
        entity.status = employee.status().name();
        entity.createdAt = employee.createdAt();
        return entity;
    }

    Employee toDomain() {
        return Employee.restore(id, new EmployeeName(name), new Email(email), departmentId, positionId,
                EmployeeStatus.of(status), createdAt);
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

    /** Não expõe nome nem e-mail em logs (ADR 0005). */
    @Override
    public String toString() {
        return "EmployeeJpaEntity[id=" + id + "]";
    }
}
