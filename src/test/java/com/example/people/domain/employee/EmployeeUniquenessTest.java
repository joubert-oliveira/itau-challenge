package com.example.people.domain.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.people.domain.shared.AlreadyExistsException;
import org.junit.jupiter.api.Test;

class EmployeeUniquenessTest {

    private final EmployeeRepository repository = mock(EmployeeRepository.class);
    private final EmployeeUniqueness uniqueness = new EmployeeUniqueness(repository);

    private final Email email = new Email("ana.teste@example.com");

    @Test
    void passesWhenEmailIsFree() {
        assertThatCode(() -> uniqueness.ensureUnique(email)).doesNotThrowAnyException();
    }

    @Test
    void rejectsTakenEmail() {
        when(repository.existsByEmail(email)).thenReturn(true);

        assertThatThrownBy(() -> uniqueness.ensureUnique(email))
                .isInstanceOfSatisfying(AlreadyExistsException.class,
                        e -> assertThat(e.code()).isEqualTo("EMPLOYEE_EMAIL_TAKEN"));
    }
}
