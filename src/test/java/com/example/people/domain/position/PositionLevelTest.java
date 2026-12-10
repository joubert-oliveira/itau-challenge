package com.example.people.domain.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.domain.shared.InvalidFieldException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PositionLevelTest {

    @ParameterizedTest
    @CsvSource({
        "JUNIOR, JUNIOR",
        "pleno, PLENO",
        "' Senior ', SENIOR",
    })
    void acceptsAnyCaseAndSurroundingSpaces(String input, PositionLevel expected) {
        assertThat(PositionLevel.of(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"TRAINEE", "SÊNIOR", "JR", "PLENO II", "ESPECIALISTA-SENIOR"})
    void rejectsValuesOutsideTheList(String invalid) {
        assertThatThrownBy(() -> PositionLevel.of(invalid))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> {
                    assertThat(e.field()).isEqualTo("level");
                    assertThat(e.code()).isEqualTo("INVALID_FIELD");
                });
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsBlank(String blank) {
        assertThatThrownBy(() -> PositionLevel.of(blank))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("level"));
    }

    @Test
    void messageListsAllowedLevels() {
        assertThatThrownBy(() -> PositionLevel.of("TRAINEE"))
                .hasMessage("level must be one of: JUNIOR, PLENO, SENIOR.");
    }
}
