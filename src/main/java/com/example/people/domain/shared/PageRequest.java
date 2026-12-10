package com.example.people.domain.shared;

/**
 * Página pedida pelo cliente (spec, GET /api/v1/employees): {@code page}
 * a partir de 0, {@code size} de 1 a 100. Fora disso é 400, sem ajuste
 * silencioso.
 */
public record PageRequest(int page, int size) {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    public PageRequest {
        if (page < 0) {
            throw new InvalidFieldException("page", "page must be zero or greater.");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidFieldException("size", "size must be between 1 and " + MAX_SIZE + ".");
        }
    }

    /** Usa os valores padrão quando {@code page} ou {@code size} não vieram. */
    public static PageRequest of(Integer page, Integer size) {
        return new PageRequest(page == null ? DEFAULT_PAGE : page, size == null ? DEFAULT_SIZE : size);
    }
}
