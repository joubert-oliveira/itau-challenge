package com.example.people.domain.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.domain.shared.InvalidFieldException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class EmployeeStatusTest {

    @ParameterizedTest
    @CsvSource({
        "ACTIVE, ACTIVE",
        "inactive, INACTIVE",
        "' Active ', ACTIVE",
    })
    void acceptsAnyCaseAndSurroundingSpaces(String input, EmployeeStatus expected) {
        assertThat(EmployeeStatus.of(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"DELETED", "ATIVO", "INACTIVEX"})
    void rejectsValuesOutsideTheList(String invalid) {
        assertThatThrownBy(() -> EmployeeStatus.of(invalid))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("status"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsBlank(String blank) {
        assertThatThrownBy(() -> EmployeeStatus.of(blank))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("status"));
    }

    @Test
    void messageListsAllowedValues() {
        assertThatThrownBy(() -> EmployeeStatus.of("DELETED"))
                .hasMessage("status must be one of: ACTIVE, INACTIVE.");
    }
}
