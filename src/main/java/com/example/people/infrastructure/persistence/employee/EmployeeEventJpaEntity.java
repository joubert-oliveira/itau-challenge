package com.example.people.infrastructure.persistence.employee;

import com.example.people.domain.employee.EmployeeHistoryEntry;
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

/** Linha da tabela {@code employee_events} (histórico). Separada do domínio (ADR 0001). */
@Entity
@Table(name = "employee_events")
class EmployeeEventJpaEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "previous_status", length = EmployeeStatus.MAX_LENGTH)
    private String previousStatus;

    @Column(name = "new_status", nullable = false, length = EmployeeStatus.MAX_LENGTH)
    private String newStatus;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Transient
    private boolean isNew = true;

    protected EmployeeEventJpaEntity() {
        // exigido pelo JPA
    }

    static EmployeeEventJpaEntity from(EmployeeHistoryEntry entry) {
        EmployeeEventJpaEntity entity = new EmployeeEventJpaEntity();
        entity.id = entry.id();
        entity.eventId = entry.eventId();
        entity.employeeId = entry.employeeId();
        entity.eventType = entry.eventType();
        entity.previousStatus = entry.previousStatus() == null ? null : entry.previousStatus().name();
        entity.newStatus = entry.newStatus().name();
        entity.occurredAt = entry.occurredAt();
        entity.recordedAt = entry.recordedAt();
        return entity;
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
