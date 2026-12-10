package com.example.people.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.lang.ArchRule;

/**
 * Regras da ADR 0001, parametrizadas pelo pacote base para que possam ser
 * verificadas também contra classes de exemplo que as violam.
 */
final class ArchitectureRules {

    private ArchitectureRules() {
    }

    /** O domain não importa Spring, JPA, Hibernate nem Jackson. */
    static ArchRule domainHasNoFrameworkDependencies(String basePackage) {
        return noClasses()
                .that().resideInAPackage(basePackage + ".domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..",
                        "jakarta.persistence..",
                        "org.hibernate..",
                        "com.fasterxml.jackson..",
                        "tools.jackson..")
                .because("o domain é Java puro (ADR 0001)")
                .allowEmptyShould(true);
    }

    /** Dependências apontam para o domain; ninguém depende de adaptadores. */
    static ArchRule layersPointToDomain(String basePackage) {
        return layeredArchitecture()
                .consideringOnlyDependenciesInLayers()
                .withOptionalLayers(true)
                .layer("Domain").definedBy(basePackage + ".domain..")
                .layer("Application").definedBy(basePackage + ".application..")
                .layer("Infrastructure").definedBy(basePackage + ".infrastructure..")
                .layer("Interfaces").definedBy(basePackage + ".interfaces..")
                .whereLayer("Interfaces").mayNotBeAccessedByAnyLayer()
                .whereLayer("Infrastructure").mayNotBeAccessedByAnyLayer()
                .whereLayer("Application").mayOnlyBeAccessedByLayers("Infrastructure", "Interfaces")
                .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Infrastructure", "Interfaces")
                .because("dependências apontam para o domain (ADR 0001)")
                .allowEmptyShould(true);
    }
}
