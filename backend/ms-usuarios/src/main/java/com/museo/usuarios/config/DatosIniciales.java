package com.museo.usuarios.config;

import com.museo.usuarios.model.Rol;
import com.museo.usuarios.model.Usuario;
import com.museo.usuarios.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/** Los 4 usuarios de prueba (mismos ids y correos que SeedData.kt), con la contraseña cifrada. */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;

    public DatosIniciales(UsuarioRepository repositorio, PasswordEncoder cifrador) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
    }

    @Override
    public void run(String... args) {
        if (repositorio.count() > 0) return;
        repositorio.saveAll(List.of(
                new Usuario("u01", "Admin Demo", "admin@museo.test", cifrador.encode("Admin123"), Rol.ADMINISTRADOR),
                new Usuario("u02", "Investigador Demo", "investigador@museo.test", cifrador.encode("Invest123"), Rol.INVESTIGADOR),
                new Usuario("u03", "Cliente Uno", "cliente1@museo.test", cifrador.encode("Cliente123"), Rol.CLIENTE),
                new Usuario("u04", "Cliente Dos", "cliente2@museo.test", cifrador.encode("Cliente123"), Rol.CLIENTE)
        ));
        log.info("Se cargaron {} usuarios de prueba", repositorio.count());
    }
}
