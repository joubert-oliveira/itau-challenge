package com.example.people.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.example.people.EmployeeFixture;
import com.example.people.IntegrationTest;
import com.example.people.application.employee.EmployeeResult;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.kafka.KafkaContainer;

/**
 * Kafka fora do ar (spec, critério de aceite 6): o colaborador é salvo, o
 * evento fica no outbox e é publicado quando o Kafka volta.
 *
 * <p>Contexto e containers próprios (a propriedade só separa o contexto),
 * para a pausa do Kafka não afetar os outros testes.
 */
@IntegrationTest
@TestPropertySource(properties = "people.test.context=kafka-outage")
class KafkaOutageIntegrationTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private KafkaContainer kafkaContainer;

    @Test
    void eventIsPublishedWhenKafkaComesBack() {
        var docker = DockerClientFactory.instance().client();
        docker.pauseContainerCmd(kafkaContainer.getContainerId()).exec();
        EmployeeResult employee;
        try {
            employee = EmployeeFixture.createEmployee(context);

            assertThat(jdbc.queryForObject("SELECT count(*) FROM employees WHERE id = ?", Integer.class,
                    employee.id())).isEqualTo(1);
            // o publicador tenta e falha (timeouts de 5 a 10 s): o evento continua pendente
            await().during(Duration.ofSeconds(12)).atMost(Duration.ofSeconds(15))
                    .until(() -> pending(employee.id()) == 1);
        } finally {
            docker.unpauseContainerCmd(kafkaContainer.getContainerId()).exec();
        }

        await().atMost(Duration.ofSeconds(60)).until(() -> pending(employee.id()) == 0);
        await().atMost(Duration.ofSeconds(60)).until(() -> jdbc.queryForObject(
                "SELECT count(*) FROM employee_events WHERE employee_id = ?", Integer.class, employee.id()) == 1);
    }

    private int pending(UUID employeeId) {
        return jdbc.queryForObject("SELECT count(*) FROM outbox WHERE aggregate_id = ? AND published_at IS NULL",
                Integer.class, employeeId);
    }
}
