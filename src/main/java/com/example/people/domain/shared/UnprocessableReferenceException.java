package com.example.people.domain.shared;

/**
 * O pedido é válido, mas cita um recurso que não existe (422), como um
 * {@code departmentId} sem registro (ADR 0012). {@code field} é o nome do
 * campo no JSON. Difere de {@link NotFoundException}, que é o recurso pedido
 * diretamente (404).
 */
public class UnprocessableReferenceException extends DomainException {

    private final String field;

    public UnprocessableReferenceException(String code, String field, String message) {
        super(code, message);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
