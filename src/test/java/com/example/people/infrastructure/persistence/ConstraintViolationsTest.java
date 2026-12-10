package com.example.people.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.people.domain.employee.EmployeeErrors;
import java.sql.SQLException;
import java.util.Map;
import java.util.function.Supplier;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class ConstraintViolationsTest {

    private static final String DB_MESSAGE =
            "duplicate key value violates unique constraint. Detail: Key (email)=(ana.teste@example.com)";
    private static final Map<String, Supplier<RuntimeException>> ERRORS =
            Map.of("uk_employees_email", EmployeeErrors::emailTaken);

    @Test
    void translatesByHibernateConstraintName() {
        RuntimeException translated = ConstraintViolations.translate(violation("UK_EMPLOYEES_EMAIL"), ERRORS);

        assertThat(translated).hasMessage(EmployeeErrors.emailTaken().getMessage());
    }

    @Test
    void translatesByDatabaseMessageWhenNameIsMissing() {
        DataIntegrityViolationException exception = new DataIntegrityViolationException("x",
                new SQLException("Unique index violation: PUBLIC.UK_EMPLOYEES_EMAIL"));

        assertThat(ConstraintViolations.translate(exception, ERRORS))
                .hasMessage(EmployeeErrors.emailTaken().getMessage());
    }

    @Test
    void unknownConstraintKeepsOnlyItsName() {
        RuntimeException translated = ConstraintViolations.translate(violation("uk_other"), ERRORS);

        assertThat(translated).isInstanceOf(UnmappedConstraintViolationException.class)
                .hasMessage("Unmapped constraint violation: uk_other")
                .hasNoCause();
    }

    @Test
    void unknownConstraintWithoutNameDoesNotCarryDatabaseMessage() {
        // a mensagem do banco traz o valor da linha: não pode ir para o log (ADR 0013)
        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(DB_MESSAGE, new SQLException(DB_MESSAGE));

        RuntimeException translated = ConstraintViolations.translate(exception, Map.of());

        assertThat(translated).hasMessage("Unmapped constraint violation: unknown").hasNoCause();
    }

    private static DataIntegrityViolationException violation(String constraintName) {
        return new DataIntegrityViolationException(DB_MESSAGE,
                new ConstraintViolationException(DB_MESSAGE, new SQLException(DB_MESSAGE), constraintName));
    }
}
