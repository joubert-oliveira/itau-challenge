package com.example.people.infrastructure.messaging;

/**
 * Mensagem que não dá para ler: JSON inválido, campo faltando ou tipo
 * desconhecido. Tentar de novo não resolve: no Kafka vai direto para a DLQ
 * (ADR 0014). A mensagem não repete o conteúdo recebido.
 */
public class InvalidEventException extends RuntimeException {

    public InvalidEventException(String message) {
        super(message);
    }
}
