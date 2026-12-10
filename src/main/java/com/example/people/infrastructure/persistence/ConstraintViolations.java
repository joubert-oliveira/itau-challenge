package com.example.people.infrastructure.persistence;

import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Traduz violação de constraint em erro de domínio, pelo nome da constraint
 * (ADR 0009). Constraint desconhecida vira
 * {@link UnmappedConstraintViolationException}, sem a causa original, porque
 * a mensagem do banco traz os valores da linha (ADR 0013).
 */
public final class ConstraintViolations {

    static final String UNKNOWN = "unknown";

    private ConstraintViolations() {
    }

    /**
     * @param errors nome da constraint (minúsculas, como na migration) → erro de domínio
     * @return o erro de domínio, ou {@link UnmappedConstraintViolationException}
     *     se nenhuma constraint conhecida bater
     */
    public static RuntimeException translate(DataIntegrityViolationException exception,
            Map<String, Supplier<RuntimeException>> errors) {
        String violated = violatedConstraint(exception);
        return errors.entrySet().stream()
                .filter(entry -> violated.contains(entry.getKey()))
                .findFirst()
                .<RuntimeException>map(entry -> entry.getValue().get())
                .orElseGet(() -> new UnmappedConstraintViolationException(constraintName(exception)));
    }

    /** Diz se a violação foi da constraint {@code name} (minúsculas, como na migration). */
    public static boolean violates(DataIntegrityViolationException exception, String name) {
        return violatedConstraint(exception).contains(name);
    }

    /**
     * Nome da constraint informado pelo Hibernate; se ausente, a mensagem do
     * banco. Em minúsculas: o PostgreSQL e o H2 escrevem os nomes de jeitos
     * diferentes. Serve só para comparar: a mensagem nunca vai para o log.
     */
    private static String violatedConstraint(DataIntegrityViolationException exception) {
        String name = hibernateConstraintName(exception);
        if (name != null) {
            return name;
        }
        String message = exception.getMostSpecificCause().getMessage();
        return message == null ? "" : message.toLowerCase(Locale.ROOT);
    }

    /** Só o nome informado pelo Hibernate é seguro para o log; sem ele, {@value #UNKNOWN}. */
    private static String constraintName(DataIntegrityViolationException exception) {
        String name = hibernateConstraintName(exception);
        return name == null ? UNKNOWN : name;
    }

    private static String hibernateConstraintName(DataIntegrityViolationException exception) {
        if (exception.getCause() instanceof ConstraintViolationException violation
                && violation.getConstraintName() != null) {
            return violation.getConstraintName().toLowerCase(Locale.ROOT);
        }
        return null;
    }
}
