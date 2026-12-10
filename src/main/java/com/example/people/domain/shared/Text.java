package com.example.people.domain.shared;

/** Regras de texto comuns (spec, seção Unicidade): trim, obrigatório e tamanho. */
public final class Text {

    private Text() {
    }

    /**
     * Remove os espaços das pontas e valida.
     *
     * @return o texto sem espaços nas pontas
     * @throws InvalidFieldException se vazio depois do trim ou maior que {@code maxLength}
     */
    public static String required(String field, String value, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new InvalidFieldException(field, field + " is required.");
        }
        String trimmed = value.strip();
        if (trimmed.length() > maxLength) {
            throw new InvalidFieldException(field, field + " must have at most " + maxLength + " characters.");
        }
        return trimmed;
    }
}
