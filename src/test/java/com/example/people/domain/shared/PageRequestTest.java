package com.example.people.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PageRequestTest {

    @Test
    void usesDefaultsWhenMissing() {
        assertThat(PageRequest.of(null, null)).isEqualTo(new PageRequest(0, 20));
    }

    @Test
    void acceptsLimits() {
        assertThat(PageRequest.of(0, 1).size()).isEqualTo(1);
        assertThat(PageRequest.of(5, 100).size()).isEqualTo(100);
    }

    @Test
    void rejectsNegativePage() {
        assertThatThrownBy(() -> PageRequest.of(-1, null))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> {
                    assertThat(e.field()).isEqualTo("page");
                    assertThat(e.getMessage()).isEqualTo("page must be zero or greater.");
                });
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 101})
    void rejectsSizeOutsideLimits(int size) {
        assertThatThrownBy(() -> PageRequest.of(null, size))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> {
                    assertThat(e.field()).isEqualTo("size");
                    assertThat(e.getMessage()).isEqualTo("size must be between 1 and 100.");
                });
    }
}
