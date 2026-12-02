package com.dsc5003.fooddelivery.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI foodDeliveryOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Food Delivery System API")
                .version("1.0.0")
                .description("DSC5003 Track 1 - customer app and merchant back-office. "
                        + "Endpoints map to the indexed queries Q1-Q15b from Part A."));
    }
}
