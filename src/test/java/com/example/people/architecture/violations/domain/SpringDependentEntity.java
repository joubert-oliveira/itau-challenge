package com.example.people.architecture.violations.domain;

import org.springframework.util.Assert;

/** Violação proposital: domain importando Spring. Usada só pelo ArchitectureRulesTest. */
public class SpringDependentEntity {

    public SpringDependentEntity(String name) {
        Assert.hasText(name, "name");
    }
}
