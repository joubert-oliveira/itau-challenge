package com.example.people.domain.employee;

import com.example.people.domain.shared.InvalidFieldException;
import com.example.people.domain.shared.Text;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/** Situação do colaborador. Aceita sem diferenciar maiúsculas; sempre em maiúsculas. */
public enum EmployeeStatus {
    ACTIVE,
    INACTIVE;

    static final String FIELD = "status";
    /** Maior nome entre as situações; a coluna do banco usa este tamanho. */
    public static final int MAX_LENGTH = 8;

    private static final String ALLOWED = Arrays.stream(values())
            .map(Enum::name)
            .collect(Collectors.joining(", "));

    /**
     * Converte o texto recebido na situação.
     *
     * @throws InvalidFieldException se vazio ou fora da lista
     */
    public static EmployeeStatus of(String value) {
        String normalized = Text.required(FIELD, value, MAX_LENGTH).toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(status -> status.name().equals(normalized))
                .findFirst()
                .orElseThrow(() -> new InvalidFieldException(FIELD, FIELD + " must be one of: " + ALLOWED + "."));
    }
}
