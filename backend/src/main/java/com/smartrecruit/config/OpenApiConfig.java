package com.smartrecruit.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Informations affichées en haut de Swagger (/docs)
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI smartRecruitOpenApi() {
        return new OpenAPI().info(new Info()
                .title("SmartRecruit — API Backend")
                .version("v1")
                .description("Offres d'emploi, candidatures et analyse IA des CV (appel au micro-service FastAPI)."));
    }
}
