package br.com.uniproof.integration.api;

import br.com.uniproof.integration.api.beans.AdminFolder;
import br.com.uniproof.integration.api.beans.AdminFolderAddress;
import br.com.uniproof.integration.api.beans.AdminFolderAddressRequest;
import br.com.uniproof.integration.api.client.UniproofAdminClient;
import br.com.uniproof.integration.api.config.UniproofApiConfig;
import br.com.uniproof.integration.api.service.UniproofApiAdminFolderService;
import br.com.uniproof.integration.api.service.UniproofApiCoreService;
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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The admin folder routes through the production client wiring, against a local server that
 * records each call and answers like the API (the root folders of a company over two pages).
 */
@SpringBootTest(classes = UniproofAdminFolderClientTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE)
class UniproofAdminFolderClientTest {

    @Configuration
    @EnableAutoConfiguration
    @EnableFeignClients(clients = UniproofAdminClient.class)
    @Import({UniproofApiConfig.class, UniproofApiCoreService.class, UniproofApiAdminFolderService.class})
    static class TestConfig {
    }

    record Call(String method, String path, String query, String token, String body) {
    }

    private static final HttpServer SERVER;
    private static final List<Call> CALLS = new CopyOnWriteArrayList<>();
    private static final Map<String, String> ANSWERS = new ConcurrentHashMap<>();

    static {
        try {
            SERVER = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        SERVER.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getRawQuery();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String answer;
            if (path.equals("/api/auth")) {
                answer = "{\"token\":\"" + fakeJwt() + "\"}";
            } else {
                CALLS.add(new Call(exchange.getRequestMethod(), path, query,
                        exchange.getRequestHeaders().getFirst("X-Company-Token"), body));
                answer = ANSWERS.getOrDefault(exchange.getRequestMethod() + " " + path + "?" + query,
                        ANSWERS.getOrDefault(exchange.getRequestMethod() + " " + path, "{}"));
            }
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(exchange.getRequestMethod().equals("POST") ? 201 : 200, bytes.length);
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

    @BeforeEach
    void reset() {
        CALLS.clear();
        ANSWERS.clear();
    }

    @Autowired
    private UniproofApiAdminFolderService service;

    @Test
    void listsEveryRootFolderOfTheCompanyPageByPage() {
        ANSWERS.put("GET /api/admin/folders?ownerType=Company&ownerId=1124&limit=100&offset=0", folders(0, 100));
        ANSWERS.put("GET /api/admin/folders?ownerType=Company&ownerId=1124&limit=100&offset=100", folders(100, 3));

        List<AdminFolder> folders = service.listCompanyRootFolders(1124L);

        assertThat(folders).hasSize(103);
        assertThat(folders.get(102).getDescription()).isEqualTo("29.383.051/0001-21");
        assertThat(CALLS).extracting(Call::query).containsExactly(
                "ownerType=Company&ownerId=1124&limit=100&offset=0",
                "ownerType=Company&ownerId=1124&limit=100&offset=100");
        assertThat(CALLS).allSatisfy(c -> assertThat(c.token()).isEqualTo("admin-token"));
    }

    @Test
    void stopsWhenAPageBringsNothingNew() {
        // the same full page every time: no endless listing
        ANSWERS.put("GET /api/admin/folders", folders(0, 100));

        assertThat(service.listCompanyRootFolders(1124L)).hasSize(100);
        assertThat(CALLS).hasSize(2);
    }

    @Test
    void createsAFolderAtTheRootOfTheCompany() {
        ANSWERS.put("POST /api/admin/folders", """
                {"id":"f-1","sequentialId":77,"ownerType":"Company","ownerId":1124,"parentId":null,
                 "name":"JRE MASTER","description":"29.383.051/0001-21",
                 "owner":{"id":1124,"type":"Company","name":"VIVABEM"},"address":null,"children":[]}""");

        AdminFolder folder = service.createCompanyRootFolder(1124L, "JRE MASTER", "29.383.051/0001-21");

        assertThat(folder.getSequentialId()).isEqualTo(77L);
        assertThat(folder.getOwner().getName()).isEqualTo("VIVABEM");
        Call call = CALLS.getFirst();
        assertThat(call.method()).isEqualTo("POST");
        assertThat(call.token()).isEqualTo("admin-token");
        // no parentId: the API puts it at the root
        assertThat(call.body()).contains("\"ownerType\":\"Company\"", "\"ownerId\":1124", "\"name\":\"JRE MASTER\"")
                .doesNotContain("parentId");
    }

    @Test
    void updatesOnlyNameAndDescription() {
        ANSWERS.put("PUT /api/admin/folders/f-1", "{\"id\":\"f-1\",\"name\":\"NOVO\"}");

        assertThat(service.updateFolder("f-1", "NOVO", "29.383.051/0001-21").getName()).isEqualTo("NOVO");
        assertThat(CALLS.getFirst().body()).contains("\"name\":\"NOVO\"", "\"description\"")
                .doesNotContain("ownerType", "ownerId");
    }

    @Test
    void savesTheAddressCreatingOrReplacingIt() {
        ANSWERS.put("GET /api/admin/folders/f-1", """
                {"id":"f-1","address":{"id":9,"zipCode":"13015904","city":{"id":3509502,"name":"Campinas","state":"SP"}}}""");
        ANSWERS.put("GET /api/admin/folders/f-2", "{\"id\":\"f-2\",\"address\":null}");
        ANSWERS.put("PUT /api/admin/folders/f-1/address/9", "{\"id\":9,\"number\":\"221\"}");
        ANSWERS.put("POST /api/admin/folders/f-2/address", "{\"id\":10,\"number\":\"221\"}");
        AdminFolderAddressRequest address = AdminFolderAddressRequest.builder()
                .cityId(3509502L).zipCode("13015904").address("Rua A").number("221").district("Centro").build();

        AdminFolder withAddress = service.getFolder("f-1");
        assertThat(withAddress.getAddress().getCity().getName()).isEqualTo("Campinas");
        AdminFolderAddress replaced = service.saveFolderAddress(withAddress, address);
        AdminFolderAddress created = service.saveFolderAddress(service.getFolder("f-2"), address);

        assertThat(replaced.getId()).isEqualTo(9L);
        assertThat(created.getId()).isEqualTo(10L);
        assertThat(CALLS).extracting(c -> c.method() + " " + c.path()).containsExactly(
                "GET /api/admin/folders/f-1", "PUT /api/admin/folders/f-1/address/9",
                "GET /api/admin/folders/f-2", "POST /api/admin/folders/f-2/address");
        assertThat(CALLS.get(1).body()).contains("\"cityId\":3509502", "\"zipCode\":\"13015904\"")
                .doesNotContain("complement", "email");
    }

    private static String folders(int from, int count) {
        return IntStream.range(from, from + count)
                .mapToObj(i -> "{\"id\":\"f-" + i + "\",\"sequentialId\":" + i
                        + ",\"ownerType\":\"Company\",\"ownerId\":1124,\"name\":\"Pasta " + i
                        + "\",\"description\":\"29.383.051/0001-21\"}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    private static String fakeJwt() {
        long now = System.currentTimeMillis() / 1000;
        Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
        String header = enc.encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        String payload = enc.encodeToString(("{\"iat\":" + now + ",\"exp\":" + (now + 3600) + "}")
                .getBytes(StandardCharsets.UTF_8));
        return header + "." + payload + ".sig";
    }
}
