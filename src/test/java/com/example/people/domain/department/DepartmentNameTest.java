package com.example.people.domain.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.domain.shared.InvalidFieldException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class DepartmentNameTest {

    @Test
    void keepsCaseAndRemovesSurroundingSpaces() {
        DepartmentName name = new DepartmentName("  Recursos Humanos  ");

        assertThat(name.value()).isEqualTo("Recursos Humanos");
    }

    @Test
    void keyIgnoresCase() {
        assertThat(new DepartmentName("RH").key()).isEqualTo(new DepartmentName(" rh ").key());
    }

    @Test
    void acceptsMaxLength() {
        String longest = "a".repeat(DepartmentName.MAX_LENGTH);

        assertThat(new DepartmentName(longest).value()).hasSize(DepartmentName.MAX_LENGTH);
    }

    @Test
    void rejectsLongerThanMax() {
        String tooLong = "a".repeat(DepartmentName.MAX_LENGTH + 1);

        assertThatThrownBy(() -> new DepartmentName(tooLong))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("name"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void rejectsBlank(String blank) {
        assertThatThrownBy(() -> new DepartmentName(blank))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> {
                    assertThat(e.field()).isEqualTo("name");
                    assertThat(e.code()).isEqualTo("INVALID_FIELD");
                });
    }
}
