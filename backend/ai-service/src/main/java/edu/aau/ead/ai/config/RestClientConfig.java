package edu.aau.ead.ai.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    // Plain (non-load-balanced) builder for Spring AI -> Ollama (http://localhost:11434)
    @Bean
    @Primary
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    // Load-balanced builder ONLY for Eureka service-to-service calls (http://EMERGENCY-CORE-SERVICE)
    @Bean
    @LoadBalanced
    @Qualifier("eurekaRestClientBuilder")
    public RestClient.Builder eurekaRestClientBuilder() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder().requestFactory(factory);
    }

    @Bean
    @Qualifier("emergencyCoreClient")
    public RestClient emergencyCoreClient(
            @Qualifier("eurekaRestClientBuilder") RestClient.Builder builder,
            @Value("${app.emergency-service.url}") String baseUrl
    ) {
        return builder.baseUrl(baseUrl).build();
    }
}