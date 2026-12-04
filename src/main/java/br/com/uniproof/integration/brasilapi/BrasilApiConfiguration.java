package br.com.uniproof.integration.brasilapi;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers {@link BrasilApiService}. Hosts that scan {@code br.com.uniproof.integration} pick it
 * up; the others opt in with
 * {@code @Import(BrasilApiConfiguration.class)}; the base URL can be changed with
 * {@code brasilapi.url}.
 */
@Configuration(proxyBeanMethods = false)
public class BrasilApiConfiguration {

    @Bean
    public BrasilApiService brasilApiService(@Value("${brasilapi.url:https://brasilapi.com.br/api}") String baseUrl) {
        return new BrasilApiService(baseUrl);
    }
}
