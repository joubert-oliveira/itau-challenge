package com.example.people.domain.shared;

/**
 * Erro de negócio. O {@code code} é estável e faz parte do contrato da API
 * (ADR 0009); a mensagem não traz dados pessoais.
 */
public abstract class DomainException extends RuntimeException {

    private final String code;

    protected DomainException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
