package com.example.people.domain.shared;

/** Violação de unicidade (409), venha do serviço de domínio ou da constraint. */
public class AlreadyExistsException extends DomainException {

    public AlreadyExistsException(String code, String message) {
        super(code, message);
    }
}
