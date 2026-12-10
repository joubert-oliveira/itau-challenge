package com.example.people.domain.shared;

/** Campo inválido (400). {@code field} é o nome do campo no JSON. */
public class InvalidFieldException extends DomainException {

    public static final String CODE = "INVALID_FIELD";

    private final String field;

    public InvalidFieldException(String field, String message) {
        super(CODE, message);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
