package com.example.people.domain.shared;

import java.util.UUID;

/** Regras comuns de identificadores recebidos do cliente. */
public final class Ids {

    private Ids() {
    }

    /**
     * @return o próprio id
     * @throws InvalidFieldException se nulo
     */
    public static UUID required(String field, UUID value) {
        if (value == null) {
            throw new InvalidFieldException(field, field + " is required.");
        }
        return value;
    }
}
