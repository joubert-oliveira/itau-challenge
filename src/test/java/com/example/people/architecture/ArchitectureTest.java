package com.example.people.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class ArchitectureTest {

    private static final String BASE_PACKAGE = "com.example.people";

    private static final JavaClasses PRODUCTION_CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(BASE_PACKAGE);

    @Test
    void domainHasNoFrameworkDependencies() {
        ArchitectureRules.domainHasNoFrameworkDependencies(BASE_PACKAGE).check(PRODUCTION_CLASSES);
    }

    @Test
    void layersPointToDomain() {
        ArchitectureRules.layersPointToDomain(BASE_PACKAGE).check(PRODUCTION_CLASSES);
    }

    @Test
    void jpaEntitiesFollowConvention() {
        ArchitectureRules.jpaEntitiesFollowConvention(BASE_PACKAGE).check(PRODUCTION_CLASSES);
    }

    @Test
    void controllersFollowConvention() {
        ArchitectureRules.controllersFollowConvention(BASE_PACKAGE).check(PRODUCTION_CLASSES);
    }

    @Test
    void useCasesFollowConvention() {
        ArchitectureRules.useCasesFollowConvention(BASE_PACKAGE).check(PRODUCTION_CLASSES);
    }

    @Test
    void infrastructureIsFreeOfCycles() {
        ArchitectureRules.infrastructureIsFreeOfCycles(BASE_PACKAGE).check(PRODUCTION_CLASSES);
    }
}
