package com.example.people.infrastructure.outbox;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Leitura do outbox pelo publicador. Só a infrastructure usa. */
public interface OutboxStore {

    /** Até {@code limit} eventos pendentes, por {@code occurred_at} e depois {@code id} (spec, seção 3). */
    List<OutboxMessage> pending(int limit);

    /** Marca os eventos como publicados numa escrita só (ADR 0020). */
    void markPublished(List<UUID> eventIds, Instant publishedAt);
}
