package com.example.people.skills;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Confere se o que uma skill cita ainda existe no repositório: arquivos,
 * métodos de classes do projeto, identificadores longos (nomes de teste),
 * ADRs e requests da collection do Postman pelo número ({@code 1.5}). Pega a skill que ficou velha porque o código mudou
 * (docs/skills/README.md, "Como verificar se as skills continuam funcionando").
 */
final class SkillReferences {

    static final Path SKILLS = Path.of(".claude/skills");
    static final Path MAIN = Path.of("src/main/java/com/example/people");
    static final Path TEST = Path.of("src/test/java/com/example/people");
    static final Path POSTMAN = Path.of("postman/people-service.postman_collection.json");

    private static final Pattern CODE = Pattern.compile("`([^`]+)`");
    private static final Pattern FILE = Pattern.compile("[\\w./-]+\\.(java|sql|md|yaml|yml|kts|json)");
    private static final Pattern CLASS_METHOD = Pattern.compile("([A-Z]\\w*)\\.([a-z]\\w*)(\\(.*\\))?");
    private static final Pattern LONG_IDENTIFIER = Pattern.compile("[a-z][a-z0-9]*(?:[A-Z][a-z0-9]*){3,}");
    private static final Pattern POSTMAN_REQUEST = Pattern.compile("\\d+\\.\\d+");
    private static final Pattern ADR = Pattern.compile("\\b(00\\d\\d)\\b");
    private static final List<String> PLACEHOLDERS = List.of("<", ">", "{", "}", "*", "...", " ");
    private static final List<String> SKIPPED_DIRS = List.of("build", ".gradle", ".git", ".idea", "node_modules");

    /** O que foi conferido e o que não existe mais. */
    record Result(int checked, List<String> problems) {
    }

    private final Path root;
    private final Map<String, List<Path>> filesByName = new HashMap<>();
    private final Map<String, String> sourceByClass = new HashMap<>();
    private final StringBuilder allSource = new StringBuilder();
    private String postmanCollection = "";

    SkillReferences(Path root) {
        this.root = root;
        index();
    }

    static List<Path> skillFiles() {
        try (Stream<Path> paths = Files.walk(SKILLS)) {
            return paths.filter(p -> p.getFileName().toString().equals("SKILL.md")).sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    Result check(String skillText) {
        Set<String> problems = new LinkedHashSet<>();
        int checked = 0;

        Matcher code = CODE.matcher(skillText);
        while (code.find()) {
            String token = code.group(1).trim();
            if (PLACEHOLDERS.stream().anyMatch(token::contains) && !CLASS_METHOD.matcher(token).matches()) {
                continue;
            }
            if (FILE.matcher(token).matches()) {
                checked++;
                if (!fileExists(token)) {
                    problems.add("arquivo não encontrado: " + token);
                }
            } else if (POSTMAN_REQUEST.matcher(token).matches()) {
                checked++;
                if (!postmanRequestExists(token)) {
                    problems.add("request não encontrada na collection: " + token);
                }
            } else if (CLASS_METHOD.matcher(token).matches()) {
                Matcher m = CLASS_METHOD.matcher(token);
                m.matches();
                String source = sourceByClass.get(m.group(1));
                if (source == null) {
                    continue; // classe de fora do projeto (UUID, Instant...)
                }
                checked++;
                if (!Pattern.compile("\\b" + m.group(2) + "\\s*\\(").matcher(source).find()) {
                    problems.add("método não encontrado: " + m.group(1) + "." + m.group(2));
                }
            } else if (LONG_IDENTIFIER.matcher(token).matches()) {
                checked++;
                if (!Pattern.compile("\\b" + token + "\\b").matcher(allSource).find()) {
                    problems.add("identificador não encontrado no código: " + token);
                }
            }
        }

        Matcher adr = ADR.matcher(skillText);
        Set<String> adrs = new LinkedHashSet<>();
        while (adr.find()) {
            adrs.add(adr.group(1));
        }
        for (String number : adrs) {
            checked++;
            if (!adrExists(number)) {
                problems.add("ADR não encontrada: " + number);
            }
        }
        return new Result(checked, new ArrayList<>(problems));
    }

    private boolean fileExists(String token) {
        if (!token.contains("/")) {
            return filesByName.containsKey(token);
        }
        return Stream.of(root, root.resolve(MAIN), root.resolve(TEST))
                .anyMatch(base -> Files.isRegularFile(base.resolve(token)));
    }

    /** Uma request cujo nome começa pelo número: {@code "1.5 Nome ausente → 400"}. */
    private boolean postmanRequestExists(String number) {
        return Pattern.compile("\"name\":\\s*\"" + Pattern.quote(number) + " ").matcher(postmanCollection).find();
    }

    private boolean adrExists(String number) {
        return filesByName.keySet().stream()
                .anyMatch(name -> name.startsWith(number + "-") && name.endsWith(".md")
                        && filesByName.get(name).stream().anyMatch(p -> p.startsWith(root.resolve("docs/adr"))));
    }

    private void index() {
        try (Stream<Path> paths = Files.walk(root)) {
            paths.filter(Files::isRegularFile)
                    .filter(p -> SKIPPED_DIRS.stream().noneMatch(dir -> root.relativize(p).startsWith(dir)))
                    .forEach(this::add);
            Path collection = root.resolve(POSTMAN);
            if (Files.isRegularFile(collection)) {
                postmanCollection = Files.readString(collection);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void add(Path file) {
        String name = file.getFileName().toString();
        filesByName.computeIfAbsent(name, k -> new ArrayList<>()).add(file);
        if (name.endsWith(".java") && root.relativize(file).startsWith("src")) {
            try {
                String source = Files.readString(file);
                sourceByClass.put(name.substring(0, name.length() - ".java".length()), source);
                allSource.append(source).append('\n');
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
