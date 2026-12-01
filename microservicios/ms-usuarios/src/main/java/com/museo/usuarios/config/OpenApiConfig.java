package com.museo.usuarios.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI: botón «Authorize» para probar endpoints con JWT (p. ej. GET /api/auth/yo).
 * El token se obtiene con POST /api/auth/login en este mismo servicio (puerto 8084).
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
                        "Token devuelto por POST /api/auth/login o /api/auth/registro. "
                                + "Pegar solo el valor del campo «token», sin escribir «Bearer ».");
        return new OpenAPI()
                .info(new Info()
                        .title("ms-usuarios")
                        .description("Autenticación y emisión del JWT usado por el resto de microservicios."))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT, esquema))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }
}