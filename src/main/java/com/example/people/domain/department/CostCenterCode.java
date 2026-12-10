package com.example.people.domain.department;

import com.example.people.domain.shared.InvalidFieldException;
import com.example.people.domain.shared.Text;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Código do centro de custo: obrigatório, até 20 caracteres alfanuméricos,
 * guardado em maiúsculas (ADR 0007).
 */
public record CostCenterCode(String value) {

    public static final int MAX_LENGTH = 20;
    static final String FIELD = "costCenterCode";
    private static final Pattern ALPHANUMERIC = Pattern.compile("[A-Z0-9]+");

    public CostCenterCode {
        value = Text.required(FIELD, value, MAX_LENGTH).toUpperCase(Locale.ROOT);
        if (!ALPHANUMERIC.matcher(value).matches()) {
            throw new InvalidFieldException(FIELD, FIELD + " must contain only letters and digits.");
        }
    }
}
