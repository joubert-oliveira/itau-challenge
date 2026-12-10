package com.example.people.infrastructure.persistence;

/**
 * Violação de constraint sem tradução para erro de domínio. Leva só o nome
 * da constraint, nunca a causa original: a mensagem do banco traz os valores
 * da linha (ex.: o e-mail), que não podem ir para o log (ADR 0005, ADR 0013).
 */
public class UnmappedConstraintViolationException extends RuntimeException {

    public UnmappedConstraintViolationException(String constraintName) {
        super("Unmapped constraint violation: " + constraintName);
    }
}
