package com.example.people.domain.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.domain.shared.InvalidFieldException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PositionTitleTest {

    @Test
    void keepsCaseAndRemovesSurroundingSpaces() {
        assertThat(new PositionTitle("  Analista de Dados ").value()).isEqualTo("Analista de Dados");
    }

    @Test
    void keyIgnoresCase() {
        assertThat(new PositionTitle("Analista").key()).isEqualTo(new PositionTitle(" ANALISTA ").key());
    }

    @Test
    void acceptsMaxLength() {
        assertThat(new PositionTitle("a".repeat(PositionTitle.MAX_LENGTH)).value())
                .hasSize(PositionTitle.MAX_LENGTH);
    }

    @Test
    void rejectsLongerThanMax() {
        String tooLong = "a".repeat(PositionTitle.MAX_LENGTH + 1);

        assertThatThrownBy(() -> new PositionTitle(tooLong))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("title"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void rejectsBlank(String blank) {
        assertThatThrownBy(() -> new PositionTitle(blank))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> {
                    assertThat(e.field()).isEqualTo("title");
                    assertThat(e.code()).isEqualTo("INVALID_FIELD");
                });
    }
}
