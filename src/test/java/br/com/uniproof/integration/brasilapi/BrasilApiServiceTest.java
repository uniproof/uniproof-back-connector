package br.com.uniproof.integration.brasilapi;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BrasilApiServiceTest {

    private static final String CNPJ_JSON = """
            {"cnpj":"07863253000138","razao_social":"VALESOFT - MASTER ASSESSORIA EM INFORMATICA LTDA",
             "nome_fantasia":"JRE MASTER","descricao_situacao_cadastral":"ATIVA",
             "descricao_tipo_de_logradouro":"RUA","logradouro":"PARANA","numero":"472","complemento":"",
             "bairro":"JARDIM CALIFORNIA","municipio":"TAUBATE","codigo_municipio_ibge":3554102,
             "uf":"SP","cep":"12061040","qsa":[{"nome_socio":"X"}]}""";

    private HttpServer server;
    private final Map<String, List<Integer>> script = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> calls = new ConcurrentHashMap<>();
    private final List<Duration> waits = new CopyOnWriteArrayList<>();
    private BrasilApiService service;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            int call = calls.computeIfAbsent(path, k -> new AtomicInteger()).getAndIncrement();
            List<Integer> statuses = script.getOrDefault(path, List.of(404));
            int status = statuses.get(Math.min(call, statuses.size() - 1));
            String body = status == 200 && path.startsWith("/api/cnpj/") ? CNPJ_JSON
                    : status == 200 ? "{\"cep\":\"12061040\",\"state\":\"SP\",\"city\":\"Taubaté\",\"street\":\"Rua Paraná\"}"
                    : "{\"message\":\"x\"}";
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        service = new BrasilApiService("http://127.0.0.1:" + server.getAddress().getPort() + "/api/", waits::add);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void findsACnpjWithOrWithoutPunctuation() {
        script.put("/api/cnpj/v1/07863253000138", List.of(200));

        CnpjInfo info = service.findCnpj("07.863.253/0001-38").orElseThrow();

        assertThat(info.getRazaoSocial()).isEqualTo("VALESOFT - MASTER ASSESSORIA EM INFORMATICA LTDA");
        assertThat(info.getNumero()).isEqualTo("472");
        assertThat(info.getCodigoMunicipioIbge()).isEqualTo(3554102L);
        assertThat(info.getEndereco()).isEqualTo("RUA PARANA");
        assertThat(info.getCep()).isEqualTo("12061040");
    }

    @Test
    void unknownOrMalformedCnpjIsEmpty() {
        assertThat(service.findCnpj("11.111.111/1111-11")).isEmpty();
        assertThat(service.findCnpj("123")).isEmpty();
        // malformed input never reaches the API
        assertThat(calls).containsOnlyKeys("/api/cnpj/v1/11111111111111");
    }

    @Test
    void rateLimitIsTriedAgainWithAGrowingWait() {
        script.put("/api/cnpj/v1/07863253000138", List.of(429, 503, 200));

        assertThat(service.findCnpj("07863253000138")).isPresent();
        assertThat(waits).containsExactly(Duration.ofSeconds(2), Duration.ofSeconds(4));
    }

    @Test
    void givesUpWithAnExceptionWhenTheApiNeverAnswers() {
        script.put("/api/cnpj/v1/07863253000138", List.of(429));

        assertThatThrownBy(() -> service.findCnpj("07863253000138"))
                .isInstanceOf(BrasilApiException.class)
                .hasMessageContaining("HTTP 429");
        assertThat(calls.get("/api/cnpj/v1/07863253000138").get()).isEqualTo(BrasilApiService.ATTEMPTS);
    }

    @Test
    void findsACep() {
        script.put("/api/cep/v2/12061040", List.of(200));

        CepInfo cep = service.findCep("12061-040").orElseThrow();

        assertThat(cep.getCity()).isEqualTo("Taubaté");
        assertThat(cep.getState()).isEqualTo("SP");
        assertThat(service.findCep("1206")).isEmpty();
    }

    @Test
    void streetIsNotPrefixedTwice() {
        CnpjInfo info = new CnpjInfo();
        info.setTipoLogradouro("RUA");
        info.setLogradouro("RUA PARANA");
        assertThat(info.getEndereco()).isEqualTo("RUA PARANA");
        info.setLogradouro(" ");
        assertThat(info.getEndereco()).isNull();
    }
}
