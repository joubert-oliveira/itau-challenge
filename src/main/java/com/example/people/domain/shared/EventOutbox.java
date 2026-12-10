package com.example.people.domain.shared;

/**
 * Port do outbox (ADR 0003): guarda o evento na mesma transação da mudança
 * que o gerou. Quem publica é um processo à parte.
 */
public interface EventOutbox {

    void append(DomainEvent event);
}
