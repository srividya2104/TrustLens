package com.trustlens.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * Shared application beans (such as the HTTP client used for external APIs).
 */
@Configuration
public class AppConfig {

    /**
     * Creates a RestTemplate with sensible connect and read timeouts so
     * slow external APIs cannot hang backend threads forever.
     */
    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(10).toMillis());
        factory.setReadTimeout((int) Duration.ofSeconds(25).toMillis());
        return new RestTemplate(factory);
    }
}
