package com.example.people.domain.employee;

import com.example.people.domain.shared.Text;
import java.util.Locale;

/**
 * Nome do colaborador: obrigatório, até 150 caracteres, guardado como
 * informado (sem espaços nas pontas). {@link #key()} ordena listas sem
 * diferenciar maiúsculas, igual no PostgreSQL e no H2.
 */
public record EmployeeName(String value) {

    public static final int MAX_LENGTH = 150;
    static final String FIELD = "name";

    public EmployeeName {
        value = Text.required(FIELD, value, MAX_LENGTH);
    }

    /** Chave de ordenação: o nome em minúsculas. */
    public String key() {
        return value.toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return "EmployeeName[***]";
    }
}
