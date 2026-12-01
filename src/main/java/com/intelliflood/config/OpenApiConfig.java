package com.intelliflood.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI intellifloodOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("IntelliFlood API")
                        .version("1.0.0")
                        .description("""
                                API du système d'alerte précoce d'inondation IntelliFlood (Spring Boot / Java 21).
                                - Capteurs : en-tête `X-API-Key`
                                - Autorités / Admin : en-tête `X-Admin-Key`
                                - Pagination : paramètres `page` (0-indexé) et `size` (max 100), réponse `PageResponse`
                                - Rate Limiting : en-têtes `X-RateLimit-Limit`, `X-RateLimit-Remaining`, `Retry-After` (HTTP 429)
                                """))
                .components(new Components()
                        .addSecuritySchemes("ApiKeyAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-API-Key"))
                        .addSecuritySchemes("AdminKeyAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-Admin-Key")));
    }
}
