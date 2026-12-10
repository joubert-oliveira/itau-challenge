package com.example.people.domain.position;

import com.example.people.domain.shared.Text;
import java.util.Locale;

/**
 * Título do cargo: obrigatório, até 100 caracteres, guardado como informado
 * (sem espaços nas pontas). A unicidade usa {@link #key()} junto com o nível
 * (ADR 0007).
 */
public record PositionTitle(String value) {

    public static final int MAX_LENGTH = 100;
    static final String FIELD = "title";

    public PositionTitle {
        value = Text.required(FIELD, value, MAX_LENGTH);
    }

    /** Chave de unicidade: o título em minúsculas. */
    public String key() {
        return value.toLowerCase(Locale.ROOT);
    }
}
