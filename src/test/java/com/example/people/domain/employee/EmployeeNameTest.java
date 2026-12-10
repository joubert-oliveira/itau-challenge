package com.example.people.domain.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.domain.shared.InvalidFieldException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class EmployeeNameTest {

    @Test
    void trimsAndKeepsCase() {
        assertThat(new EmployeeName("  Ana Teste ").value()).isEqualTo("Ana Teste");
    }

    @Test
    void keyIsLowercase() {
        assertThat(new EmployeeName("Ana Teste").key()).isEqualTo("ana teste");
    }

    @Test
    void acceptsMaxLength() {
        assertThat(new EmployeeName("a".repeat(EmployeeName.MAX_LENGTH)).value()).hasSize(150);
    }

    @Test
    void rejectsOverMaxLength() {
        assertThatThrownBy(() -> new EmployeeName("a".repeat(EmployeeName.MAX_LENGTH + 1)))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> {
                    assertThat(e.field()).isEqualTo("name");
                    assertThat(e.getMessage()).isEqualTo("name must have at most 150 characters.");
                });
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsBlank(String blank) {
        assertThatThrownBy(() -> new EmployeeName(blank))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("name"));
    }

    @Test
    void toStringHidesName() {
        assertThat(new EmployeeName("Ana Teste").toString()).doesNotContain("Ana");
    }
}
