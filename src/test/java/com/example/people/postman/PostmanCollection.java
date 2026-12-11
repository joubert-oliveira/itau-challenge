package com.example.people.postman;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Compara os endpoints da API (o OpenAPI do {@code /v3/api-docs}) com as
 * requests da collection do Postman (docs/skills/README.md,
 * skill postman-collection).
 *
 * <p>Uma request cobre um endpoint quando o verbo é o mesmo e o caminho casa
 * com o modelo do jeito que o Spring casa: segmento literal com literal,
 * {@code {id}} com qualquer segmento. Havendo mais de um modelo possível,
 * vale o com mais segmentos literais: {@code /employees/search} é a busca, não
 * o GET por id. Só caminhos sob {@code /api/} entram na comparação.
 */
final class PostmanCollection {

    static final Path FILE = Path.of("postman/people-service.postman_collection.json");

    private static final String API_PREFIX = "/api/";
    private static final Set<String> HTTP_METHODS = Set.of("get", "post", "put", "patch", "delete");
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    /** Verbo e caminho, ex.: {@code GET /api/v1/employees/{id}}. */
    record Route(String method, String path) {

        @Override
        public String toString() {
            return method + " " + path;
        }
    }

    /**
     * Endpoints da API sem nenhuma request na collection, e requests da
     * collection que não casam com nenhum endpoint (endpoint removido ou
     * renomeado).
     */
    record Result(List<Route> missingInCollection, List<Route> unknownInApi) {
    }

    private PostmanCollection() {
    }

    static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Endpoints sob {@code /api/} declarados no OpenAPI. */
    static List<Route> apiRoutes(String openApiJson) {
        List<Route> routes = new ArrayList<>();
        JsonNode paths = MAPPER.readTree(openApiJson).path("paths");
        for (String path : paths.propertyNames()) {
            if (!path.startsWith(API_PREFIX)) {
                continue;
            }
            for (String method : paths.get(path).propertyNames()) {
                if (HTTP_METHODS.contains(method)) {
                    routes.add(new Route(method.toUpperCase(Locale.ROOT), path));
                }
            }
        }
        return routes;
    }

    /** Requests da collection sob {@code /api/}, sem query string, em qualquer pasta. */
    static List<Route> collectionRoutes(String collectionJson) {
        List<Route> routes = new ArrayList<>();
        collect(MAPPER.readTree(collectionJson).path("item"), routes);
        return routes;
    }

    static Result compare(List<Route> api, List<Route> collection) {
        Set<Route> covered = new LinkedHashSet<>();
        Set<Route> unknown = new LinkedHashSet<>();
        for (Route request : collection) {
            bestMatch(request, api).ifPresentOrElse(covered::add, () -> unknown.add(request));
        }
        List<Route> missing = api.stream().filter(route -> !covered.contains(route)).toList();
        return new Result(missing, List.copyOf(unknown));
    }

    private static void collect(JsonNode items, List<Route> routes) {
        for (JsonNode item : items) {
            if (item.has("item")) {
                collect(item.get("item"), routes);
                continue;
            }
            JsonNode request = item.path("request");
            List<String> segments = new ArrayList<>();
            request.path("url").path("path").forEach(segment -> segments.add(segment.asString()));
            String path = "/" + String.join("/", segments);
            if (path.startsWith(API_PREFIX)) {
                routes.add(new Route(request.path("method").asString().toUpperCase(Locale.ROOT), path));
            }
        }
    }

    private static Optional<Route> bestMatch(Route request, List<Route> api) {
        String[] requestSegments = segments(request.path());
        return api.stream()
                .filter(route -> route.method().equals(request.method()))
                .filter(route -> matches(segments(route.path()), requestSegments))
                .max(Comparator.comparingLong(route -> literalCount(segments(route.path()))));
    }

    private static boolean matches(String[] template, String[] request) {
        if (template.length != request.length) {
            return false;
        }
        for (int i = 0; i < template.length; i++) {
            if (!isVariable(template[i]) && !template[i].equals(request[i])) {
                return false;
            }
        }
        return true;
    }

    private static long literalCount(String[] template) {
        return Arrays.stream(template).filter(segment -> !isVariable(segment)).count();
    }

    private static boolean isVariable(String segment) {
        return segment.startsWith("{") && segment.endsWith("}");
    }

    private static String[] segments(String path) {
        return path.substring(1).split("/");
    }
}
