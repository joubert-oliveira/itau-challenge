package com.example.people.domain.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.people.domain.shared.InvalidFieldException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class EmailTest {

    @Test
    void trimsAndStoresInLowercase() {
        assertThat(new Email("  Ana.Teste@Example.COM ").value()).isEqualTo("ana.teste@example.com");
    }

    @Test
    void acceptsMaxLength() {
        String local = "a".repeat(Email.MAX_LENGTH - "@example.com".length());

        assertThat(new Email(local + "@example.com").value()).hasSize(Email.MAX_LENGTH);
    }

    @Test
    void rejectsOverMaxLength() {
        String local = "a".repeat(Email.MAX_LENGTH - "@example.com".length() + 1);

        assertThatThrownBy(() -> new Email(local + "@example.com"))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("email"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana", "ana@", "@example.com", "ana@example", "ana teste@example.com",
        "ana@@example.com", "ana@exa mple.com"})
    void rejectsInvalidFormat(String invalid) {
        assertThatThrownBy(() -> new Email(invalid))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> {
                    assertThat(e.field()).isEqualTo("email");
                    assertThat(e.getMessage()).isEqualTo("email must be a valid e-mail address.");
                });
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsBlank(String blank) {
        assertThatThrownBy(() -> new Email(blank))
                .isInstanceOfSatisfying(InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo("email"));
    }

    @Test
    void toStringHidesAddress() {
        assertThat(new Email("ana.teste@example.com").toString()).doesNotContain("ana");
    }
}
