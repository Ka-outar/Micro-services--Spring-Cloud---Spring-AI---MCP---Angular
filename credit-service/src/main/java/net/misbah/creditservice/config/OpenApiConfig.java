package net.misbah.creditservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI avec le bouton Authorize (coller le token Keycloak). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI creditOpenApi() {
        return new OpenAPI()
                .info(new Info().title("Credit Service API").version("1.0")
                        .description("Demandes de credit E-Bank (canaux Angular et Telegram)"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
