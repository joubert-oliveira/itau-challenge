package com.example.people.domain.shared;

/** Recurso pedido diretamente não existe (404). */
public class NotFoundException extends DomainException {

    public NotFoundException(String code, String message) {
        super(code, message);
    }
}
