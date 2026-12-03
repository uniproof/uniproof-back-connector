package br.com.uniproof.integration.api;

import br.com.uniproof.integration.api.client.UniproofLargeFilesNotaryClient;
import br.com.uniproof.integration.api.client.UniproofNotaryClient;
import br.com.uniproof.integration.api.config.UniproofApiConfig;
import br.com.uniproof.integration.api.service.UniproofApiCoreService;
import br.com.uniproof.integration.api.service.UniproofApiNotaryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.cloud.openfeign.FeignClientFactory;
import org.springframework.cloud.openfeign.support.FeignHttpMessageConverters;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A client's message converters are filled when its context starts, before any call, so
 * concurrent first calls never see the half-built list of spring-cloud-openfeign 5.0.2.
 * Its own context (no calls made in it) keeps the check independent of other tests.
 */
@SpringBootTest(classes = UniproofClientConvertersWarmUpTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "uniproof.api.restUrl=http://127.0.0.1:9",
                "uniproof.api.serviceUrl=http://127.0.0.1:9",
                "uniproof.api.notary=notary-token",
                "uniproof.api.admin=admin-token",
                "uniproof.api.login.email=service@example.com",
                "uniproof.api.login.pass=secret",
        })
class UniproofClientConvertersWarmUpTest {

    @Configuration
    @EnableAutoConfiguration
    @EnableFeignClients(clients = UniproofNotaryClient.class)
    @Import({UniproofApiConfig.class, UniproofApiCoreService.class,
            UniproofApiNotaryService.class, UniproofLargeFilesNotaryClient.class})
    static class TestConfig {
    }

    @Autowired
    private FeignClientFactory feignClientFactory;

    @Test
    void fillsTheMessageConvertersBeforeTheFirstCall() {
        // the client's context was started with the application, not by the lookup below
        assertTrue(feignClientFactory.getContextNames().contains("notaries"));
        FeignHttpMessageConverters converters = feignClientFactory.getInstance("notaries", FeignHttpMessageConverters.class);

        List<?> filled = (List<?>) ReflectionTestUtils.getField(converters, "converters");

        assertNotNull(filled);
        assertFalse(filled.isEmpty());
    }
}
