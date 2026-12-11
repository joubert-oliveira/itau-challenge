package com.example.people.skills;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Cada skill aponta para arquivos, testes e ADRs reais como exemplo. Se o
 * código muda e a skill não, ela passa a ensinar o que não existe mais: o
 * build falha aqui (docs/skills/README.md).
 */
class SkillReferencesTest {

    /** Abaixo disso, o teste provavelmente parou de entender o formato da skill. */
    private static final int MIN_CHECKED = 20;

    private static final SkillReferences REFERENCES = new SkillReferences(Path.of(""));

    static List<Path> skills() {
        return SkillReferences.skillFiles();
    }

    @Test
    void skillsExist() {
        assertThat(skills())
                .as("nenhuma skill em %s: o teste rodaria sem verificar nada", SkillReferences.SKILLS)
                .isNotEmpty();
    }

    @ParameterizedTest
    @MethodSource("skills")
    void everyReferenceInTheSkillExists(Path skill) throws IOException {
        SkillReferences.Result result = REFERENCES.check(Files.readString(skill));

        assertThat(result.problems())
                .as("%s cita o que não existe mais; atualize a skill junto com o código", skill)
                .isEmpty();
    }

    @ParameterizedTest
    @MethodSource("skills")
    void checksEnoughReferences(Path skill) throws IOException {
        SkillReferences.Result result = REFERENCES.check(Files.readString(skill));

        assertThat(result.checked())
                .as("%s: poucas referências conferidas; o formato da skill mudou?", skill)
                .isGreaterThanOrEqualTo(MIN_CHECKED);
    }

    @Test
    void reportsEachKindOfBrokenReference() {
        // Montado aqui para não aparecer inteiro neste arquivo, que também é código indexado.
        String missingTest = "department" + "WithSameNameIsRejectedTwice";
        String skill = """
                | Entidade | `domain/department/Departament.java` | ok: `domain/department/Department.java` |
                Método: `DepartmentController.remove`, existente: `DepartmentController.create`.
                Teste: `%s`. Externa, ignorada: `UUID.randomUUID()`.
                Placeholder, ignorado: `V{n}__verbo_objeto.sql`. Veja a ADR 0099 e a ADR 0001.
                Request do Postman: `9.99`, existente: `1.5`.
                """.formatted(missingTest);

        SkillReferences.Result result = REFERENCES.check(skill);

        assertThat(result.problems()).containsExactly(
                "arquivo não encontrado: domain/department/Departament.java",
                "método não encontrado: DepartmentController.remove",
                "identificador não encontrado no código: " + missingTest,
                "request não encontrada na collection: 9.99",
                "ADR não encontrada: 0099");
        assertThat(result.checked()).isEqualTo(9);
    }
}
