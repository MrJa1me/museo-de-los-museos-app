package com.museo.usuarios.seguridad;

import com.museo.usuarios.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Crea y valida los tokens JWT. Un token tiene tres partes: encabezado, datos (claims) y firma.
 * La firma usa la clave secreta (HMAC-SHA; la librería elige la variante según el largo de la clave): si alguien cambia el rol dentro del token, la firma deja de coincidir.
 */
@Component
public class JwtServicio {

    private final SecretKey clave;
    private final long expiracionMs;

    public JwtServicio(@Value("${jwt.secreto}") String secreto,
                       @Value("${jwt.expiracion-minutos}") long minutos) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.expiracionMs = minutos * 60_000;
    }

    /** sub = id del usuario; además se guardan el rol y el nombre para que los otros microservicios no consulten la base. */
    public String generar(Usuario usuario) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(usuario.getId())
                .claim("rol", usuario.getRol().name())
                .claim("nombre", usuario.getNombre())
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expiracionMs))
                .signWith(clave)
                .compact();
    }

    /** Devuelve los datos del token o lanza JwtException si la firma no coincide o ya expiró. */
    public Claims validar(String token) throws JwtException {
        return Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
    }
}
