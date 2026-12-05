package com.museo.museos.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Revisa el token JWT antes de que la petición llegue al controlador.
 *  - GET es público: un invitado puede ver el mapa.
 *  - POST, PUT, PATCH y DELETE exigen "Authorization: Bearer <token>" (si no, 401)
 *    y un rol con permiso (si no, 403).
 * La firma se valida con la misma clave secreta de ms-usuarios, sin consultarle nada.
 */
@Component
public class JwtFiltro extends OncePerRequestFilter {

    private final SecretKey clave;

    public JwtFiltro(@Value("${jwt.secreto}") String secreto) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    /** Solo se protege /api/**: Swagger, la consola H2 y las imágenes quedan públicas. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest peticion) {
        return !peticion.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String metodo = peticion.getMethod();
        if ("GET".equals(metodo) || "OPTIONS".equals(metodo)) {
            cadena.doFilter(peticion, respuesta);
            return;
        }

        String cabecera = peticion.getHeader("Authorization");
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            responderError(respuesta, 401, "Debes iniciar sesión para hacer esta acción");
            return;
        }

        Claims datos;
        try {
            datos = Jwts.parser().verifyWith(clave).build().parseSignedClaims(cabecera.substring(7)).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            responderError(respuesta, 401, "Tu sesión expiró o el token no es válido");
            return;
        }

        String rol = datos.get("rol", String.class);
        if (!rolPermitido(metodo, peticion.getRequestURI(), rol)) {
            responderError(respuesta, 403, "Tu perfil no tiene permiso para esta acción");
            return;
        }

        // El controlador puede leer quién hizo la petición con request.getAttribute("userId")
        peticion.setAttribute("userId", datos.getSubject());
        peticion.setAttribute("rol", rol);
        cadena.doFilter(peticion, respuesta);
    }

    /** Reglas de ms-museos: aprobar = Administrador; eliminar = Administrador o Investigador; crear, editar y subir imagen = Investigador. */
    static boolean rolPermitido(String metodo, String ruta, String rol) {
        if (ruta.endsWith("/aprobar")) return "ADMINISTRADOR".equals(rol);
        if ("DELETE".equals(metodo)) return "ADMINISTRADOR".equals(rol) || "INVESTIGADOR".equals(rol);
        return "INVESTIGADOR".equals(rol);
    }

    /** Mismo formato JSON que GlobalExceptionHandler, así la app muestra el "mensaje". */
    private static void responderError(HttpServletResponse respuesta, int estado, String mensaje) throws IOException {
        respuesta.setStatus(estado);
        respuesta.setContentType("application/json;charset=UTF-8");
        respuesta.getWriter().write("{\"estado\":" + estado + ",\"mensaje\":\"" + mensaje + "\"}");
    }
}
