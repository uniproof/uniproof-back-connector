package br.com.uniproof.integration.api;

import br.com.uniproof.integration.api.beans.ApiResponse;
import br.com.uniproof.integration.api.beans.Container;
import br.com.uniproof.integration.api.client.UniproofLargeFilesNotaryClient;
import br.com.uniproof.integration.api.client.UniproofNotaryClient;
import br.com.uniproof.integration.api.config.UniproofApiConfig;
import br.com.uniproof.integration.api.service.UniproofApiCoreService;
import br.com.uniproof.integration.api.service.UniproofApiNotaryService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Folder lookups and edits through the notary GraphQL operations, with the production Feign
 * wiring against a local server.
 */
@SpringBootTest(classes = UniproofNotaryFoldersTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE)
class UniproofNotaryFoldersTest {

    @Configuration
    @EnableAutoConfiguration
    @EnableFeignClients(clients = UniproofNotaryClient.class)
    @Import({UniproofApiConfig.class, UniproofApiCoreService.class,
            UniproofApiNotaryService.class, UniproofLargeFilesNotaryClient.class})
    static class TestConfig {
    }

    private static final HttpServer SERVER;
    private static final AtomicReference<String> GRAPHQL_ANSWER = new AtomicReference<>();
    private static final List<String> GRAPHQL_BODIES = new CopyOnWriteArrayList<>();
    private static final List<String> COMPANY_TOKENS = new CopyOnWriteArrayList<>();

    static {
        try {
            SERVER = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        SERVER.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String request = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String body;
            if (path.equals("/api/auth")) {
                body = "{\"token\":\"" + fakeToken() + "\"}";
            } else {
                GRAPHQL_BODIES.add(request);
                COMPANY_TOKENS.add(exchange.getRequestHeaders().getFirst("X-Company-Token"));
                body = GRAPHQL_ANSWER.get();
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        SERVER.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        String url = "http://127.0.0.1:" + SERVER.getAddress().getPort();
        registry.add("uniproof.api.restUrl", () -> url);
        registry.add("uniproof.api.serviceUrl", () -> url);
        registry.add("uniproof.api.notary", () -> "notary-token");
        registry.add("uniproof.api.admin", () -> "admin-token");
        registry.add("uniproof.api.login.email", () -> "service@example.com");
        registry.add("uniproof.api.login.pass", () -> "secret");
    }

    @AfterAll
    static void stopServer() {
        SERVER.stop(0);
    }

    @Autowired
    private UniproofApiNotaryService service;

    @BeforeEach
    void clear() {
        GRAPHQL_BODIES.clear();
        COMPANY_TOKENS.clear();
    }

    @Test
    void listsOnlyTheCompanyOwnFolders() {
        GRAPHQL_ANSWER.set("""
                {"data":{"notaryContainers":[
                  {"id":"a","sequentialId":"10","name":"TAMOIO II","description":"20.819.452/0001-07","deleted":false,
                   "owner":{"id":"1124","type":"Company"}},
                  {"id":"b","sequentialId":"11","name":"Pasta da role","deleted":false,"owner":{"id":"10","type":"Role"}},
                  {"id":"c","sequentialId":"12","name":"Publica","deleted":false,"owner":null},
                  {"id":"d","sequentialId":"13","name":"Outra empresa","deleted":false,"owner":{"id":"4","type":"Company"}}
                ]}}""");

        ApiResponse<List<Container>> response = service.listCompanyFolders(1124L, null, "notary-token");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getData()).extracting(Container::getId).containsExactly("a");
        assertThat(response.getData().getFirst().getSequentialId()).isEqualTo(10L);
        assertThat(GRAPHQL_BODIES.getFirst()).contains("notaryContainers").contains("\"ownerId\":\"1124\"")
                .contains("\"containerTypes\":[\"folder\"]").contains("\"limit\":100").contains("\"offset\":0");
        // fewer than a page: no second call
        assertThat(GRAPHQL_BODIES).hasSize(1);
        assertThat(COMPANY_TOKENS).containsExactly("notary-token");
    }

    @Test
    void graphqlErrorsComeBackAsAFailure() {
        GRAPHQL_ANSWER.set("{\"errors\":[{\"message\":\"Not allowed\"}],\"data\":null}");

        ApiResponse<List<Container>> response = service.listCompanyFolders(1124L, null, "notary-token");

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getErrorMessage()).isEqualTo("Not allowed");
    }

    @Test
    void editsNameAndDescription() {
        GRAPHQL_ANSWER.set("""
                {"data":{"notaryEditContainer":{"id":"a","sequentialId":"10","name":"NOVO","description":"20.819.452/0001-07"}}}""");

        ApiResponse<Container> response = service.editContainer("a", "NOVO", "20.819.452/0001-07", "notary-token");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getData().getName()).isEqualTo("NOVO");
        assertThat(GRAPHQL_BODIES.getFirst()).contains("notaryEditContainer").contains("\"name\":\"NOVO\"");
    }

    private static String fakeToken() {
        long now = System.currentTimeMillis() / 1000;
        Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
        String header = enc.encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        String payload = enc.encodeToString(("{\"iat\":" + now + ",\"exp\":" + (now + 3600) + "}")
                .getBytes(StandardCharsets.UTF_8));
        return header + "." + payload + ".sig";
    }
}
