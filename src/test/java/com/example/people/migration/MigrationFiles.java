package com.example.people.migration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.flywaydb.core.api.MigrationVersion;

/** Localiza migrations e scripts de rollback (ADR 0011). Caminhos relativos à raiz do projeto. */
final class MigrationFiles {

    static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
    static final Path ROLLBACKS = Path.of("db/rollback");
    static final String ROLLBACK_SUFFIX = "_rollback_plan.sql";

    private static final Pattern VERSIONED = Pattern.compile("V([0-9._]+)__.+\\.sql");

    private MigrationFiles() {
    }

    static List<String> migrations() {
        return sqlFiles(MIGRATIONS);
    }

    static List<String> rollbacks() {
        return sqlFiles(ROLLBACKS);
    }

    /** V1__create_departments.sql → V1__create_departments_rollback_plan.sql */
    static String rollbackNameOf(String migration) {
        return migration.substring(0, migration.length() - ".sql".length()) + ROLLBACK_SUFFIX;
    }

    static MigrationVersion versionOf(String fileName) {
        Matcher matcher = VERSIONED.matcher(fileName);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Not a versioned migration: " + fileName);
        }
        return MigrationVersion.fromVersion(matcher.group(1).replace('_', '.'));
    }

    /** Rollbacks da versão mais nova para a mais antiga: a ordem em que devem ser aplicados. */
    static List<String> rollbacksNewestFirst() {
        return rollbacks().stream()
                .sorted(Comparator.comparing(MigrationFiles::versionOf).reversed())
                .toList();
    }

    private static List<String> sqlFiles(Path directory) {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(".sql"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
