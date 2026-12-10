package com.example.people.migration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.people.IntegrationTest;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Os scripts de rollback funcionam no PostgreSQL real (ADR 0011): aplicados
 * da versão mais nova para a mais antiga, deixam o schema vazio e o
 * histórico do Flyway coerente, a ponto de as migrations poderem ser
 * aplicadas de novo.
 *
 * <p>Usa um schema próprio para não mexer no schema da aplicação.
 */
@IntegrationTest
class MigrationRollbackIntegrationTest {

    private static final String SCHEMA = "rollback_check";

    @Autowired
    private DataSource dataSource;

    private Flyway flyway;

    @BeforeEach
    void freshSchema() throws SQLException {
        execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
        flyway = Flyway.configure()
                .dataSource(dataSource)
                .schemas(SCHEMA)
                .locations("classpath:db/migration")
                .load();
    }

    @Test
    void rollbacksUndoAllMigrations() throws Exception {
        flyway.migrate();
        assertThat(tables()).isNotEmpty();

        for (String rollback : MigrationFiles.rollbacksNewestFirst()) {
            execute(Files.readString(MigrationFiles.ROLLBACKS.resolve(rollback)));
        }

        assertThat(tables()).containsExactly("flyway_schema_history");
        assertThat(appliedVersions()).isEmpty();
    }

    @Test
    void migrationsCanBeReappliedAfterRollback() throws Exception {
        flyway.migrate();
        for (String rollback : MigrationFiles.rollbacksNewestFirst()) {
            execute(Files.readString(MigrationFiles.ROLLBACKS.resolve(rollback)));
        }

        flyway.migrate();

        assertThat(appliedVersions()).hasSize(MigrationFiles.migrations().size());
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
    }

    private void execute(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement()) {
            statement.execute("SET search_path TO " + SCHEMA);
            statement.execute(sql);
        }
    }

    private List<String> tables() throws SQLException {
        return query("SELECT table_name FROM information_schema.tables WHERE table_schema = '" + SCHEMA
                + "' ORDER BY table_name");
    }

    private List<String> appliedVersions() throws SQLException {
        return query("SELECT version FROM " + SCHEMA + ".flyway_schema_history WHERE version IS NOT NULL");
    }

    private List<String> query(String sql) throws SQLException {
        List<String> values = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                values.add(result.getString(1));
            }
        }
        return values;
    }
}
