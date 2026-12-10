package com.example.people.domain.department;

import com.example.people.domain.shared.Text;
import java.util.Locale;

/**
 * Nome do departamento: obrigatório, até 100 caracteres, guardado como
 * informado (sem espaços nas pontas). A unicidade usa {@link #key()} (ADR 0007).
 */
public record DepartmentName(String value) {

    public static final int MAX_LENGTH = 100;
    static final String FIELD = "name";

    public DepartmentName {
        value = Text.required(FIELD, value, MAX_LENGTH);
    }

    /** Chave de unicidade: o nome em minúsculas. */
    public String key() {
        return value.toLowerCase(Locale.ROOT);
    }
}
