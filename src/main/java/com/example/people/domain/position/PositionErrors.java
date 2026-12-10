package com.example.people.domain.position;

import com.example.people.domain.shared.AlreadyExistsException;
import com.example.people.domain.shared.NotFoundException;

/**
 * Erros de negócio do cargo. Usados pelo serviço de domínio e pelo adapter
 * que traduz a constraint do banco (ADR 0009). Códigos listados na spec.
 */
public final class PositionErrors {

    public static final String ALREADY_EXISTS = "POSITION_ALREADY_EXISTS";
    public static final String NOT_FOUND = "POSITION_NOT_FOUND";

    private PositionErrors() {
    }

    public static AlreadyExistsException alreadyExists() {
        return new AlreadyExistsException(ALREADY_EXISTS, "A position with this title and level already exists.");
    }

    public static NotFoundException notFound() {
        return new NotFoundException(NOT_FOUND, "Position not found.");
    }
}
