package com.example.people.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class IdsTest {

    @Test
    void returnsGivenId() {
        UUID id = UUID.randomUUID();

        assertThat(Ids.required("departmentId", id)).isEqualTo(id);
    }

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> Ids.required("departmentId", null))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> {
                    assertThat(e.field()).isEqualTo("departmentId");
                    assertThat(e.getMessage()).isEqualTo("departmentId is required.");
                });
    }
}
