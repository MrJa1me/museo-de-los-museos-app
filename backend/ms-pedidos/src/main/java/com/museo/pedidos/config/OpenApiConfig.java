package com.museo.pedidos.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI: todas las rutas /api/** exigen JWT; aquí se habilita el botón «Authorize».
 * Obtener el token en ms-usuarios: POST http://localhost:8084/api/auth/login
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
                        "JWT emitido por ms-usuarios (login en :8084). "
                                + "Pegar solo el token; Swagger añade el prefijo Bearer.");
        return new OpenAPI()
                .info(new Info()
                        .title("ms-pedidos")
                        .description("Solicitudes de compra. Todas las operaciones /api/** requieren sesión."))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT, esquema))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }
}