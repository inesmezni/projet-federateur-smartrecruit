package com.smartrecruit.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

// Client HTTP vers le micro-service IA, avec timeout strict
@Configuration
public class AiClientConfig {

    @Bean
    public RestClient aiRestClient(@Value("${app.ai.url}") String url,
                                   @Value("${app.ai.timeout-seconds}") int timeoutSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        return RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }
}
