package com.adplatform.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${app.recommendation.base-url}")
    private String recommendationBaseUrl;

    @Bean
    public WebClient recommendationWebClient() {
        return WebClient.builder()
                .baseUrl(recommendationBaseUrl)
                .build();
    }
}
