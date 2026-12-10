package com.example.people.architecture.violations.domain;

import com.example.people.architecture.violations.application.SomeUseCase;

/** Violação proposital: domain dependendo da application. Usada só pelo ArchitectureRulesTest. */
public class ApplicationDependentEntity {

    public void run(SomeUseCase useCase) {
        useCase.execute();
    }
}
