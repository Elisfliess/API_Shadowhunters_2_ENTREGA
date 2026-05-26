package com.senac.Shadowhunters.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ShadowHunters API")
                        .version("v1.0.0")
                        .description("""
                                API REST desenvolvida em Spring Boot para gerenciamento do universo ShadowHunters.

                                A aplicação possui CRUD completo, paginação, consultas personalizadas,
                                validação de dados, tratamento de erros, HATEOAS e documentação Swagger/OpenAPI.

                                Entidades principais:
                                - Personagem
                                - Runa
                                - Arma
                                - Instituto
                                - Missão

                                Relacionamentos:
                                - One-to-One: Personagem e Runa
                                - One-to-Many: Instituto e Personagem
                                - Many-to-Many: Missão e Personagem

                                Recursos implementados:
                                - Autenticação por X-API-Key
                                - Idempotência em POST com X-Idempotency-Key
                                - Rate Limiting por IP
                                - CORS com origens específicas
                                - Versionamento por rota e por header X-API-Version

                                Status codes principais:
                                - 200 OK
                                - 201 Created
                                - 204 No Content
                                - 400 Bad Request
                                - 401 Unauthorized
                                - 403 Forbidden
                                - 404 Not Found
                                - 409 Conflict
                                - 422 Unprocessable Entity
                                - 429 Too Many Requests
                                - 500 Internal Server Error

                                Endpoints protegidos exigem uma chave válida no header X-API-Key.
                                Para gerar uma chave, utilize: POST /api-keys/gerar.
                                """))
                .components(new Components()
                        .addSecuritySchemes("ApiKeyAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name("X-API-Key")
                                        .description("Informe a chave gerada em POST /api-keys/gerar.")));
    }
}