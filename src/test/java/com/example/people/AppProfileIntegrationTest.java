package com.example.people;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** No perfil padrão (app), a aplicação sobe com PostgreSQL e Kafka reais. */
@IntegrationTest
class AppProfileIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Test
    void startsWithPostgresql() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
        }
    }
}
