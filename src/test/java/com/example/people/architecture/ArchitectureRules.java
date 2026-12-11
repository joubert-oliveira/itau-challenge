package com.example.people.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

/**
 * Regras das ADRs 0001, 0010 e 0018, parametrizadas pelo pacote base para
 * que possam ser verificadas também contra classes de exemplo que as violam.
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

    /** Entidade JPA termina em JpaEntity e fica na infrastructure (CLAUDE.md, ADR 0001). */
    static ArchRule jpaEntitiesFollowConvention(String basePackage) {
        return classes()
                .that().areAnnotatedWith(Entity.class)
                .should().haveSimpleNameEndingWith("JpaEntity")
                .andShould().resideInAPackage(basePackage + ".infrastructure.persistence..")
                .because("entidade de domínio e entidade JPA são classes separadas (ADR 0001)");
    }

    /** Controller termina em Controller e fica em interfaces (CLAUDE.md, ADR 0010). */
    static ArchRule controllersFollowConvention(String basePackage) {
        return classes()
                .that().areAnnotatedWith(RestController.class)
                .should().haveSimpleNameEndingWith("Controller")
                .andShould().resideInAPackage(basePackage + ".interfaces.rest..")
                .because("controllers só traduzem HTTP (ADR 0010)");
    }

    /** Serviço da application é um caso de uso e termina em UseCase (CLAUDE.md, ADR 0010). */
    static ArchRule useCasesFollowConvention(String basePackage) {
        return classes()
                .that().resideInAPackage(basePackage + ".application..")
                .and().areAnnotatedWith(Service.class)
                .should().haveSimpleNameEndingWith("UseCase")
                .because("cada caso de uso é uma classe (ADR 0010)");
    }

    /**
     * Os pacotes de primeiro nível da infrastructure ({@code outbox},
     * {@code envelope}, {@code messaging}, {@code persistence}, {@code config})
     * não formam ciclo entre si (ADR 0018).
     */
    static ArchRule infrastructureIsFreeOfCycles(String basePackage) {
        return slices()
                .matching(basePackage + ".infrastructure.(*)..")
                .should().beFreeOfCycles()
                .because("um ciclo amarra os adaptadores e esconde quem depende de quem (ADR 0018)")
                .allowEmptyShould(true);
    }
}
