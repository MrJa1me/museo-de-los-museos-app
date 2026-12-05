package com.museo.usuarios;

import com.museo.usuarios.dto.LoginRequest;
import com.museo.usuarios.exception.CredencialesInvalidasException;
import com.museo.usuarios.model.Rol;
import com.museo.usuarios.seguridad.JwtServicio;
import com.museo.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Levanta el microservicio con H2 en memoria y prueba el login real con BCrypt y JWT. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebas;DB_CLOSE_DELAY=-1")
class MsUsuariosApplicationTests {

    @Autowired
    private UsuarioService servicio;

    @Autowired
    private JwtServicio jwt;

    @Test
    void login_correcto_devuelveTokenConElIdYElRol() {
        var respuesta = servicio.login(new LoginRequest("admin@museo.test", "Admin123", Rol.ADMINISTRADOR));
        var datos = jwt.validar(respuesta.token());
        assertThat(datos.getSubject()).isEqualTo("u01");
        assertThat(datos.get("rol", String.class)).isEqualTo("ADMINISTRADOR");
    }

    @Test
    void login_conContrasenaOPerfilIncorrecto_esRechazado() {
        assertThatThrownBy(() -> servicio.login(new LoginRequest("admin@museo.test", "otra", null)))
                .isInstanceOf(CredencialesInvalidasException.class);
        assertThatThrownBy(() -> servicio.login(new LoginRequest("admin@museo.test", "Admin123", Rol.CLIENTE)))
                .isInstanceOf(CredencialesInvalidasException.class);
    }
}
