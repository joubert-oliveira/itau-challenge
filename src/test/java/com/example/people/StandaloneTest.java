package com.example.people;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.ActiveProfiles;

/**
 * Teste no perfil standalone: aplicação inteira com H2 em memória, sem
 * Docker. Roda no {@code ./gradlew build}. Todos os testes com esta anotação
 * compartilham o mesmo contexto e o mesmo banco: use dados únicos.
 *
 * <p>Serve para o que muda entre H2 e PostgreSQL (ex.: como o banco
 * informa a constraint violada). O comportamento contra o banco de produção
 * fica nos testes {@link IntegrationTest}.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("standalone")
public @interface StandaloneTest {
}
