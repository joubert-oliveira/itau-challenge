package com.example.people.architecture.violations.infrastructure.messaging;

import com.example.people.architecture.violations.infrastructure.persistence.CyclicStore;

/** Publicador de exemplo que lê da persistência: metade do ciclo com CyclicStore. */
public class CyclicPublisher {

    public void publish(CyclicStore store) {
        store.save(this);
    }
}
