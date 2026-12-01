package com.museo.productos.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI: escrituras y endpoints de stock exigen JWT; GET del catálogo es público en el servidor.
 * Token: POST http://localhost:8084/api/auth/login
 */
@Configuration
public class OpenApiConfig {

    public static final String ESQUEMA_JWT = "bearerAuth";

    @Bean
    public OpenAPI openApi() {
        var esquema = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description(
                        "JWT de ms-usuarios (:8084). Administrador para CRUD; cualquier rol con sesión para disponibilidad/stock.");
        return new OpenAPI()
                .info(new Info()
                        .title("ms-productos")
                        .description("Catálogo de cursos y productos."))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT, esquema))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }
}