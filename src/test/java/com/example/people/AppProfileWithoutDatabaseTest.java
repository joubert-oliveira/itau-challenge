package com.example.people;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;

/**
 * No perfil app, sem a URL do PostgreSQL, a aplicação não sobe. Garante que
 * ela nunca cai silenciosamente no H2 em memória, que está no classpath.
 */
class AppProfileWithoutDatabaseTest {

    @Test
    void failsToStartWithoutDatasourceUrl() {
        SpringApplicationBuilder app = new SpringApplicationBuilder(PeopleServiceApplication.class)
                .profiles("app")
                .properties("server.port=0");

        assertThatThrownBy(() -> app.run().close())
                .hasStackTraceContaining("Failed to determine a suitable driver class");
    }
}
