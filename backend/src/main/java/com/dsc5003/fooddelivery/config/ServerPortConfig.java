package com.dsc5003.fooddelivery.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.server.ConfigurableWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Some hosting shells export SERVER__PORT, which Spring's relaxed binding maps onto server.port.
 * The documented switch is SERVER_PORT, so bind that explicitly through app.server.port.
 */
@Configuration
public class ServerPortConfig {

    @Bean
    public WebServerFactoryCustomizer<ConfigurableWebServerFactory> serverPortCustomizer(
            @Value("${app.server.port:8080}") int port,
            @Value("${server.port:8080}") int serverPort) {
        return factory -> {
            // @SpringBootTest(webEnvironment = RANDOM_PORT) sets server.port=0; keep it.
            if (serverPort != 0) {
                factory.setPort(port);
            }
        };
    }
}
