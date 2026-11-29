package com.example.museo_de_los_museos_app.remote.dto

/** Cuerpo de POST /api/auth/login. El rol es el perfil elegido en la pantalla de login. */
data class LoginDto(val correo: String, val contrasena: String, val rol: String)

/** Cuerpo de POST /api/auth/registro. */
data class RegistroDto(val nombre: String, val correo: String, val contrasena: String)

/** Usuario que devuelve ms-usuarios (nunca trae la contraseña). */
data class UsuarioDto(
    val id: String? = null,
    val nombre: String? = null,
    val correo: String? = null,
    val rol: String? = null
)

/** Respuesta de login y registro: el token JWT y el usuario. */
data class AuthRespuestaDto(
    val token: String? = null,
    val usuario: UsuarioDto? = null
)
