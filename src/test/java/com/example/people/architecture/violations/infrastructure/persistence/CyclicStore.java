package com.example.people.architecture.violations.infrastructure.persistence;

import com.example.people.architecture.violations.infrastructure.messaging.CyclicPublisher;

/** Repositório de exemplo que conhece o publicador: fecha o ciclo com CyclicPublisher. */
public class CyclicStore {

    public void save(CyclicPublisher publisher) {
        // sem comportamento: só existe para criar a dependência de volta
    }
}
