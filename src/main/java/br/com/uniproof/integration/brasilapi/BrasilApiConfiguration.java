package br.com.uniproof.integration.brasilapi;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Registers {@link BrasilApiService}. Hosts opt in with
 * {@code @Import(BrasilApiConfiguration.class)}; the base URL can be changed with
 * {@code brasilapi.url}.
 */
@Configuration(proxyBeanMethods = false)
@Import(BrasilApiService.class)
public class BrasilApiConfiguration {
}
