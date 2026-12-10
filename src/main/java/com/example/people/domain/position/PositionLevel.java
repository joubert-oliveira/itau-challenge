package com.example.people.domain.position;

import com.example.people.domain.shared.InvalidFieldException;
import com.example.people.domain.shared.Text;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/** Nível do cargo. Aceito sem diferenciar maiúsculas; sempre em maiúsculas (spec, Position). */
public enum PositionLevel {
    JUNIOR,
    PLENO,
    SENIOR;

    static final String FIELD = "level";
    /** Maior nome entre os níveis; a coluna do banco usa este tamanho. */
    public static final int MAX_LENGTH = 10;

    private static final String ALLOWED = Arrays.stream(values())
            .map(Enum::name)
            .collect(Collectors.joining(", "));

    /**
     * Converte o texto recebido no nível.
     *
     * @throws InvalidFieldException se vazio ou fora da lista
     */
    public static PositionLevel of(String value) {
        String normalized = Text.required(FIELD, value, MAX_LENGTH).toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(level -> level.name().equals(normalized))
                .findFirst()
                .orElseThrow(() -> new InvalidFieldException(FIELD, FIELD + " must be one of: " + ALLOWED + "."));
    }
}
