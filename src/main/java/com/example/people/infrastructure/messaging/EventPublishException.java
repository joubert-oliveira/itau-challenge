package com.example.people.infrastructure.messaging;

/** Falha ao publicar um evento do outbox. O publicador tenta de novo na próxima rodada. */
public class EventPublishException extends RuntimeException {

    public EventPublishException(String message, Throwable cause) {
        super(message, cause);
    }
}
