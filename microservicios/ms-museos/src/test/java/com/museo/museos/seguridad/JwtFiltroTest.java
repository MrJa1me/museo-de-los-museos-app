package com.museo.museos.seguridad;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

/** Prueba el filtro sin levantar el servidor: peticiones simuladas con y sin token. */
class JwtFiltroTest {

    private static final String SECRETO = "clave-de-prueba-con-mas-de-32-caracteres-123";
    private final JwtFiltro filtro = new JwtFiltro(SECRETO);

    private static String token(String rol) {
        return Jwts.builder().subject("u01").claim("rol", rol)
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    private MockHttpServletResponse ejecutar(String metodo, String ruta, String token) throws Exception {
        MockHttpServletRequest peticion = new MockHttpServletRequest(metodo, ruta);
        if (token != null) peticion.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        filtro.doFilter(peticion, respuesta, new MockFilterChain());
        return respuesta;
    }

    @Test
    void get_esPublico() throws Exception {
        assertThat(ejecutar("GET", "/api/museos", null).getStatus()).isEqualTo(200);
    }

    @Test
    void escribir_sinToken_es401() throws Exception {
        assertThat(ejecutar("POST", "/api/museos", null).getStatus()).isEqualTo(401);
        assertThat(ejecutar("POST", "/api/museos", "token.falso.x").getStatus()).isEqualTo(401);
    }

    @Test
    void aprobar_soloAdministrador() throws Exception {
        assertThat(ejecutar("PATCH", "/api/museos/m11/aprobar", token("CLIENTE")).getStatus()).isEqualTo(403);
        assertThat(ejecutar("PATCH", "/api/museos/m11/aprobar", token("ADMINISTRADOR")).getStatus()).isEqualTo(200);
    }

    @Test
    void crear_soloInvestigador() throws Exception {
        assertThat(ejecutar("POST", "/api/museos", token("CLIENTE")).getStatus()).isEqualTo(403);
        assertThat(ejecutar("POST", "/api/museos", token("INVESTIGADOR")).getStatus()).isEqualTo(200);
    }

    @Test
    void imagenesYSwagger_noPasanPorElFiltro() throws Exception {
        assertThat(ejecutar("POST", "/uploads/algo.jpg", null).getStatus()).isEqualTo(200);
    }
}
