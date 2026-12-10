package com.example.people;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;

/**
 * Teste de integração: aplicação inteira, servidor HTTP em porta aleatória,
 * PostgreSQL e Kafka reais. Todos os testes com esta anotação compartilham o
 * mesmo contexto e os mesmos containers. Roda em {@code ./gradlew integrationTest}.
 *
 * <p>Os testes não limpam o banco: cada um usa dados únicos.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Tag("integration")
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
public @interface IntegrationTest {
}
