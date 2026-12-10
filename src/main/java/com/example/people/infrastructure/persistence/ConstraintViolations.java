package com.example.people.infrastructure.persistence;

import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Traduz violação de constraint em erro de domínio, pelo nome da constraint
 * (ADR 0009). Constraint desconhecida devolve a exceção original.
 */
public final class ConstraintViolations {

    private ConstraintViolations() {
    }

    /**
     * @param errors nome da constraint (minúsculas, como na migration) → erro de domínio
     * @return o erro de domínio, ou a própria exceção se nenhuma constraint conhecida bater
     */
    public static RuntimeException translate(DataIntegrityViolationException exception,
            Map<String, Supplier<RuntimeException>> errors) {
        String violated = violatedConstraint(exception);
        return errors.entrySet().stream()
                .filter(entry -> violated.contains(entry.getKey()))
                .findFirst()
                .<RuntimeException>map(entry -> entry.getValue().get())
                .orElse(exception);
    }

    /**
     * Nome da constraint informado pelo Hibernate; se ausente, a mensagem do
     * banco. Em minúsculas: o PostgreSQL e o H2 escrevem os nomes de jeitos
     * diferentes.
     */
    private static String violatedConstraint(DataIntegrityViolationException exception) {
        Throwable cause = exception.getCause();
        if (cause instanceof ConstraintViolationException violation && violation.getConstraintName() != null) {
            return violation.getConstraintName().toLowerCase(Locale.ROOT);
        }
        String message = exception.getMostSpecificCause().getMessage();
        return message == null ? "" : message.toLowerCase(Locale.ROOT);
    }
}
