package com.example.people.migration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Toda migration tem um script de rollback com o mesmo nome mais
 * {@code _rollback_plan}, em {@code db/rollback} (ADR 0011).
 */
class MigrationRollbackConventionTest {

    @Test
    void migrationsExist() {
        assertThat(MigrationFiles.migrations())
                .as("pasta de migrations não encontrada ou vazia: o teste rodaria sem verificar nada")
                .isNotEmpty();
    }

    @Test
    void everyMigrationHasRollbackPlan() {
        List<String> expected = MigrationFiles.migrations().stream()
                .map(MigrationFiles::rollbackNameOf)
                .toList();

        assertThat(MigrationFiles.rollbacks())
                .as("cada migration em %s precisa de um rollback em %s",
                        MigrationFiles.MIGRATIONS, MigrationFiles.ROLLBACKS)
                .containsAll(expected);
    }

    @Test
    void everyRollbackPlanHasMigration() {
        List<String> expected = MigrationFiles.migrations().stream()
                .map(MigrationFiles::rollbackNameOf)
                .toList();

        assertThat(expected)
                .as("rollback sem migration correspondente (nome divergente?)")
                .containsAll(MigrationFiles.rollbacks());
    }

    @Test
    void rollbackNameFollowsMigrationName() {
        assertThat(MigrationFiles.rollbackNameOf("V1__create_departments.sql"))
                .isEqualTo("V1__create_departments_rollback_plan.sql");
    }
}
