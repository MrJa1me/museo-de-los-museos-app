package com.museo.usuarios.controller;

import com.museo.usuarios.dto.AuthResponse;
import com.museo.usuarios.dto.LoginRequest;
import com.museo.usuarios.dto.RegistroRequest;
import com.museo.usuarios.dto.UsuarioResponse;
import com.museo.usuarios.exception.CredencialesInvalidasException;
import com.museo.usuarios.seguridad.JwtServicio;
import com.museo.usuarios.service.UsuarioService;
import io.jsonwebtoken.JwtException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Registro, inicio de sesión y token JWT")
public class AuthController {

    private final UsuarioService servicio;
    private final JwtServicio jwt;

    public AuthController(UsuarioService servicio, JwtServicio jwt) {
        this.servicio = servicio;
        this.jwt = jwt;
    }

    @PostMapping("/registro")
    @SecurityRequirements
    @Operation(summary = "Crea una cuenta de Cliente y devuelve su token")
    public ResponseEntity<AuthResponse> registrar(@Valid @RequestBody RegistroRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.registrar(datos));
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Inicia sesión y devuelve el token JWT (401 si las credenciales no coinciden)")
    public AuthResponse login(@Valid @RequestBody LoginRequest datos) {
        return servicio.login(datos);
    }

    @GetMapping("/yo")
    @Operation(summary = "Devuelve el usuario dueño del token (cabecera Authorization: Bearer <token>)")
    public UsuarioResponse yo(@RequestHeader(value = "Authorization", required = false) String cabecera) {
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            throw new CredencialesInvalidasException("Falta el token");
        }
        try {
            String userId = jwt.validar(cabecera.substring(7)).getSubject();
            return servicio.obtener(userId);
        } catch (JwtException e) {
            throw new CredencialesInvalidasException("Token inválido o expirado");
        }
    }
}
