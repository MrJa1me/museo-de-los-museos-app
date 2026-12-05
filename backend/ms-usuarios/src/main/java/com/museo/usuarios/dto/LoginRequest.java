package com.museo.usuarios.dto;

import com.museo.usuarios.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** El rol es opcional: si viene, debe coincidir con el del usuario (la app lo elige en el login). */
public record LoginRequest(
        @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es válido") String correo,
        @NotBlank(message = "La contraseña es obligatoria") String contrasena,
        Rol rol
) {
}
