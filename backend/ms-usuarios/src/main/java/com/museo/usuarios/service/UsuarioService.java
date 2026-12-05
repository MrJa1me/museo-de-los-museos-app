package com.museo.usuarios.service;

import com.museo.usuarios.dto.AuthResponse;
import com.museo.usuarios.dto.LoginRequest;
import com.museo.usuarios.dto.RegistroRequest;
import com.museo.usuarios.dto.UsuarioResponse;
import com.museo.usuarios.exception.ConflictoException;
import com.museo.usuarios.exception.CredencialesInvalidasException;
import com.museo.usuarios.exception.RecursoNoEncontradoException;
import com.museo.usuarios.model.Rol;
import com.museo.usuarios.model.Usuario;
import com.museo.usuarios.repository.UsuarioRepository;
import com.museo.usuarios.seguridad.JwtServicio;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;
    private final JwtServicio jwt;

    public UsuarioService(UsuarioRepository repositorio, PasswordEncoder cifrador, JwtServicio jwt) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
        this.jwt = jwt;
    }

    /** Todo registro nuevo es Cliente; la contraseña se guarda cifrada con BCrypt. */
    @Transactional
    public AuthResponse registrar(RegistroRequest datos) {
        String correo = datos.correo().trim().toLowerCase();
        if (repositorio.existsByCorreoIgnoreCase(correo)) {
            throw new ConflictoException("El correo ya está registrado");
        }
        Usuario usuario = new Usuario(
                "u" + System.currentTimeMillis(),
                datos.nombre().trim(),
                correo,
                cifrador.encode(datos.contrasena()),
                Rol.CLIENTE
        );
        repositorio.save(usuario);
        return new AuthResponse(jwt.generar(usuario), UsuarioResponse.desde(usuario));
    }

    /** Mismo mensaje para correo inexistente y contraseña incorrecta: no se revela cuál de los dos falló. */
    public AuthResponse login(LoginRequest datos) {
        Usuario usuario = repositorio.findByCorreoIgnoreCase(datos.correo().trim())
                .filter(u -> cifrador.matches(datos.contrasena(), u.getContrasenaHash()))
                .filter(u -> datos.rol() == null || datos.rol() == u.getRol())
                .orElseThrow(() -> new CredencialesInvalidasException("Correo, contraseña o perfil incorrectos"));
        return new AuthResponse(jwt.generar(usuario), UsuarioResponse.desde(usuario));
    }

    /** Usuario dueño de un token (lo usa la app al abrirse para restaurar la sesión). */
    public UsuarioResponse obtener(String id) {
        return repositorio.findById(id)
                .map(UsuarioResponse::desde)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + id));
    }
}
