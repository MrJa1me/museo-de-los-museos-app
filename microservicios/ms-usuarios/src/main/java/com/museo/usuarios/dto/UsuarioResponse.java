package com.museo.usuarios.dto;

import com.museo.usuarios.model.Rol;
import com.museo.usuarios.model.Usuario;

/** Lo que se devuelve del usuario: nunca la contraseña ni su hash. */
public record UsuarioResponse(String id, String nombre, String correo, Rol rol) {

    public static UsuarioResponse desde(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getCorreo(), u.getRol());
    }
}
