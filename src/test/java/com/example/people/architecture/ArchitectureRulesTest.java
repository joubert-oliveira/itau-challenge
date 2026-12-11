package com.example.people.architecture;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

/**
 * Prova que as regras pegam violações reais (spec, critério de aceite 8).
 * Sem isso, uma regra com pacote errado passaria sem verificar nada.
 */
class ArchitectureRulesTest {

    private static final String VIOLATIONS_PACKAGE = "com.example.people.architecture.violations";

    private static final JavaClasses VIOLATIONS = new ClassFileImporter()
            .importPackages(VIOLATIONS_PACKAGE);

    @Test
    void failsWhenDomainImportsSpring() {
        assertThatThrownBy(() -> ArchitectureRules.domainHasNoFrameworkDependencies(VIOLATIONS_PACKAGE)
                .check(VIOLATIONS))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("SpringDependentEntity")
                .hasMessageContaining("org.springframework");
    }

    @Test
    void failsWhenDomainDependsOnApplication() {
        assertThatThrownBy(() -> ArchitectureRules.layersPointToDomain(VIOLATIONS_PACKAGE)
                .check(VIOLATIONS))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("ApplicationDependentEntity")
                .hasMessageContaining("SomeUseCase");
    }

    @Test
    void failsWhenInfrastructurePackagesDependOnEachOther() {
        assertThatThrownBy(() -> ArchitectureRules.infrastructureIsFreeOfCycles(VIOLATIONS_PACKAGE)
                .check(VIOLATIONS))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("CyclicPublisher")
                .hasMessageContaining("CyclicStore");
    }
}
