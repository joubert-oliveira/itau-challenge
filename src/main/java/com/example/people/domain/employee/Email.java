package com.example.people.domain.employee;

import com.example.people.domain.shared.InvalidFieldException;
import com.example.people.domain.shared.Text;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * E-mail do colaborador: obrigatório, até 254 caracteres, guardado em
 * minúsculas e único. O formato é pragmático (algo@dominio.tld, sem espaços):
 * quem prova que o endereço existe é o envio, não a regex.
 */
public record Email(String value) {

    public static final int MAX_LENGTH = 254;
    static final String FIELD = "email";

    private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public Email {
        value = Text.required(FIELD, value, MAX_LENGTH).toLowerCase(Locale.ROOT);
        if (!FORMAT.matcher(value).matches()) {
            throw new InvalidFieldException(FIELD, FIELD + " must be a valid e-mail address.");
        }
    }

    /** Não expõe o endereço em logs nem em mensagens (ADR 0005). */
    @Override
    public String toString() {
        return "Email[***]";
    }
}
