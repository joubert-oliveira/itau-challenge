package com.example.people.postman;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.people.postman.PostmanCollection.Result;
import com.example.people.postman.PostmanCollection.Route;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * A comparação entre API e collection, sem subir a aplicação: casos
 * quebrados de propósito provam que cada divergência é apontada
 * ({@link PostmanCollectionParityTest} compara o projeto de verdade).
 */
class PostmanCollectionTest {

    @Test
    void reportsMissingAndUnknownRoutes() {
        // Quebrado de propósito: prova que cada tipo de divergência é apontado.
        List<Route> api = List.of(
                new Route("GET", "/api/v1/employees/{id}"),
                new Route("GET", "/api/v1/employees/search"),
                new Route("PUT", "/api/v1/employees/{id}"),
                new Route("DELETE", "/api/v1/employees/{id}"));
        List<Route> collection = List.of(
                new Route("GET", "/api/v1/employees/search"),
                new Route("DELETE", "/api/v1/employees/{{employeeId}}"),
                new Route("DELETE", "/api/v1/employees/abc"),
                new Route("POST", "/api/v1/employees/search"),
                new Route("GET", "/api/v1/employees/search/extra"));

        Result result = PostmanCollection.compare(api, collection);

        // A busca casa com a rota literal, não com {id}: o GET por id continua sem request.
        assertThat(result.missingInCollection()).containsExactly(
                new Route("GET", "/api/v1/employees/{id}"),
                new Route("PUT", "/api/v1/employees/{id}"));
        assertThat(result.unknownInApi()).containsExactly(
                new Route("POST", "/api/v1/employees/search"),
                new Route("GET", "/api/v1/employees/search/extra"));
    }

    @Test
    void readsRequestsFromNestedFoldersAndIgnoresPathsOutsideTheApi() {
        String collection = """
                {"item": [
                  {"name": "0. Setup", "item": [
                    {"name": "health", "request": {"method": "GET", "url": {"path": ["actuator", "health"]}}}]},
                  {"name": "3. Colaboradores", "item": [{"name": "Cenários negativos", "item": [
                    {"name": "3.31", "request": {"method": "get",
                      "url": {"raw": "{{baseUrl}}/api/v1/employees/abc?x=1", "path": ["api", "v1", "employees", "abc"]}}}]}]},
                  {"name": "Location", "request": {"method": "GET", "url": {"path": ["{{employeeLocationPath}}"]}}}
                ]}
                """;

        assertThat(PostmanCollection.collectionRoutes(collection))
                .containsExactly(new Route("GET", "/api/v1/employees/abc"));
    }
}
