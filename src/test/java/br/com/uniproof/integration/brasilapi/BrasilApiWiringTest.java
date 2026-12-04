package br.com.uniproof.integration.brasilapi;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The service must start inside a Spring context the way hosts load it: by scanning the
 * package (as uniproof-central-br-connector does) or by importing the configuration.
 */
class BrasilApiWiringTest {

    @Configuration
    @Import(BrasilApiConfiguration.class)
    static class ImportingHost {
    }

    @Test
    void startsWhenThePackageIsScanned() {
        try (var ctx = new AnnotationConfigApplicationContext()) {
            ctx.scan("br.com.uniproof.integration.brasilapi");
            ctx.refresh();
            assertThat(ctx.getBeansOfType(BrasilApiService.class)).hasSize(1);
        }
    }

    @Test
    void startsWhenTheConfigurationIsImported() {
        try (var ctx = new AnnotationConfigApplicationContext(ImportingHost.class)) {
            assertThat(ctx.getBeansOfType(BrasilApiService.class)).hasSize(1);
        }
    }
}
