package br.com.uniproof.integration.brasilapi;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

/**
 * Lookups in BrasilAPI (https://brasilapi.com.br), free public data with no token: CNPJ
 * registration (Receita Federal) and CEP address.
 *
 * <p>Plain JDK HTTP client on purpose: BrasilAPI is not the Uniproof API, so none of the Feign
 * interceptors of this module (Uniproof token, Uniproof rate limit) may run on it.</p>
 *
 * <p>Not found and invalid input (404/400) return empty. Rate limit (429), server errors and
 * network failures are tried again with a growing wait; when the attempts run out a
 * {@link BrasilApiException} is thrown, so callers can tell "does not exist" from "could not
 * ask".</p>
 *
 * <p>Use: {@code @Import(BrasilApiConfiguration.class)} in the host application.</p>
 */
@Slf4j
@Service
public class BrasilApiService {

    static final int ATTEMPTS = 3;

    private final String baseUrl;
    private final HttpClient http;
    private final Sleeper sleeper;
    private final ObjectMapper json = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    /** Waits between attempts; replaced in tests. */
    interface Sleeper {
        void sleep(Duration duration) throws InterruptedException;
    }

    public BrasilApiService(@Value("${brasilapi.url:https://brasilapi.com.br/api}") String baseUrl) {
        this(baseUrl, d -> Thread.sleep(d.toMillis()));
    }

    BrasilApiService(String baseUrl, Sleeper sleeper) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.sleeper = sleeper;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    /** CNPJ with or without punctuation; empty when it is not 14 digits or does not exist. */
    public Optional<CnpjInfo> findCnpj(String cnpj) {
        String digits = digits(cnpj);
        if (digits.length() != 14) {
            return Optional.empty();
        }
        return get("/cnpj/v1/" + digits, CnpjInfo.class);
    }

    /** CEP with or without punctuation; empty when it is not 8 digits or does not exist. */
    public Optional<CepInfo> findCep(String cep) {
        String digits = digits(cep);
        if (digits.length() != 8) {
            return Optional.empty();
        }
        return get("/cep/v2/" + digits, CepInfo.class);
    }

    private <T> Optional<T> get(String path, Class<T> type) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json")
                .header("User-Agent", "uniproof-back-connector")
                .GET()
                .build();
        Exception last = null;
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            try {
                HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();
                if (status == 200) {
                    return Optional.ofNullable(json.readValue(response.body(), type));
                }
                if (status == 404 || status == 400) {
                    return Optional.empty();
                }
                last = new IOException("HTTP " + status);
                if (status != 429 && status < 500) {
                    break;
                }
            } catch (IOException e) {
                last = e;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BrasilApiException("Interrupted calling BrasilAPI " + path, e);
            }
            if (attempt < ATTEMPTS) {
                log.debug("BrasilAPI {} failed ({}), trying again", path, last.getMessage());
                try {
                    sleeper.sleep(Duration.ofSeconds(attempt * 2L));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new BrasilApiException("Interrupted calling BrasilAPI " + path, e);
                }
            }
        }
        throw new BrasilApiException("BrasilAPI did not answer " + path + ": " + last.getMessage(), last);
    }

    private static String digits(String value) {
        return value == null ? "" : value.replaceAll("\\D", "");
    }
}
