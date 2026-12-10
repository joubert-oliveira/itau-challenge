package com.example.people.domain.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.domain.shared.InvalidFieldException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CostCenterCodeTest {

    @Test
    void storesUppercaseWithoutSurroundingSpaces() {
        assertThat(new CostCenterCode(" cc1001 ").value()).isEqualTo("CC1001");
    }

    @Test
    void sameCodeWithDifferentCaseIsEqual() {
        assertThat(new CostCenterCode("cc1001")).isEqualTo(new CostCenterCode("CC1001"));
    }

    @Test
    void acceptsMaxLength() {
        assertThat(new CostCenterCode("A".repeat(CostCenterCode.MAX_LENGTH)).value())
                .hasSize(CostCenterCode.MAX_LENGTH);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CC-1001", "CC 1001", "CC_1001", "CÇ1001"})
    void rejectsNonAlphanumeric(String invalid) {
        assertThatThrownBy(() -> new CostCenterCode(invalid))
                .isInstanceOfSatisfying(InvalidFieldException.class,
                        e -> assertThat(e.field()).isEqualTo("costCenterCode"));
    }

    @Test
    void rejectsLongerThanMax() {
        String tooLong = "A".repeat(CostCenterCode.MAX_LENGTH + 1);

        assertThatThrownBy(() -> new CostCenterCode(tooLong))
                .isInstanceOfSatisfying(InvalidFieldException.class,
                        e -> assertThat(e.field()).isEqualTo("costCenterCode"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsBlank(String blank) {
        assertThatThrownBy(() -> new CostCenterCode(blank))
                .isInstanceOfSatisfying(InvalidFieldException.class,
                        e -> assertThat(e.field()).isEqualTo("costCenterCode"));
    }
}
