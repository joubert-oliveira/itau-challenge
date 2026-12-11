package com.example.people.postman;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.people.StandaloneTest;
import com.example.people.postman.PostmanCollection.Result;
import com.example.people.postman.PostmanCollection.Route;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Todo endpoint da API tem request na collection do Postman, e toda request
 * da collection aponta para um endpoint que existe. Endpoint novo sem
 * request, ou endpoint removido com request sobrando, falha o build
 * (docs/skills/README.md; para escrever a request, skill postman-collection).
 *
 * <p>Os endpoints vêm do {@code /v3/api-docs} da aplicação no ar, e não de uma
 * lista mantida à mão: o que o Swagger mostra é o que precisa estar na
 * collection.
 */
@StandaloneTest
class PostmanCollectionParityTest {

    /** Abaixo disso, a comparação provavelmente parou de entender um dos lados. */
    private static final int MIN_API_ROUTES = 9;

    @LocalServerPort
    private int port;

    private List<Route> api;

    @BeforeEach
    void readApi() throws IOException, InterruptedException {
        api = PostmanCollection.apiRoutes(get("/v3/api-docs"));
    }

    @Test
    void readsEnoughRoutesFromTheApi() {
        assertThat(api)
                .as("poucos endpoints lidos do /v3/api-docs: o formato do OpenAPI mudou?")
                .hasSizeGreaterThanOrEqualTo(MIN_API_ROUTES);
    }

    @Test
    void everyApiEndpointHasARequestInTheCollection() {
        Result result = compareWithCollection();

        assertThat(result.missingInCollection())
                .as("endpoint sem request em %s; acrescente com a skill postman-collection",
                        PostmanCollection.FILE)
                .isEmpty();
    }

    @Test
    void everyRequestInTheCollectionPointsToAnExistingEndpoint() {
        Result result = compareWithCollection();

        assertThat(result.unknownInApi())
                .as("request em %s para endpoint que não existe (removido ou renomeado?)",
                        PostmanCollection.FILE)
                .isEmpty();
    }

    private Result compareWithCollection() {
        List<Route> collection = PostmanCollection.collectionRoutes(PostmanCollection.read(PostmanCollection.FILE));
        return PostmanCollection.compare(api, collection);
    }

    private String get(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build();
        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("GET %s", path).isEqualTo(200);
        return response.body();
    }
}
