package com.example.museo_de_los_museos_app.repository

import com.example.museo_de_los_museos_app.model.Rol
import com.example.museo_de_los_museos_app.model.User
import com.example.museo_de_los_museos_app.remote.AuthApi
import com.example.museo_de_los_museos_app.remote.ErrorRemoto
import com.example.museo_de_los_museos_app.remote.TipoErrorRemoto
import com.example.museo_de_los_museos_app.remote.dto.AuthRespuestaDto
import com.example.museo_de_los_museos_app.remote.dto.LoginDto
import com.example.museo_de_los_museos_app.remote.dto.RegistroDto
import com.example.museo_de_los_museos_app.remote.llamar

/** Usuario autenticado y su token JWT. */
data class Sesion(val usuario: User, val token: String)

/** Inicio de sesión y registro contra ms-usuarios. */
interface AuthRepository {
    suspend fun login(correo: String, contrasena: String, rol: Rol): Result<Sesion>
    suspend fun registrar(nombre: String, correo: String, contrasena: String): Result<Sesion>
}

class AuthRepositoryRemoto(private val api: AuthApi) : AuthRepository {

    override suspend fun login(correo: String, contrasena: String, rol: Rol): Result<Sesion> =
        llamar { api.login(LoginDto(correo.trim(), contrasena, rol.name)) }.mapCatching { it.aSesion() }

    override suspend fun registrar(nombre: String, correo: String, contrasena: String): Result<Sesion> =
        llamar { api.registrar(RegistroDto(nombre.trim(), correo.trim().lowercase(), contrasena)) }.mapCatching { it.aSesion() }
}

/** La contraseña no viaja de vuelta ni se guarda en el teléfono: el campo queda vacío. */
internal fun AuthRespuestaDto.aSesion(): Sesion {
    val dto = usuario
    val rol = Rol.entries.firstOrNull { it.name == dto?.rol }
    if (token.isNullOrBlank() || dto?.id.isNullOrBlank() || rol == null) {
        throw ErrorRemoto(TipoErrorRemoto.DESCONOCIDO, "Respuesta de login incompleta")
    }
    return Sesion(
        usuario = User(id = dto!!.id!!, nombre = dto.nombre.orEmpty(), correo = dto.correo.orEmpty(), contrasena = "", rol = rol),
        token = token!!
    )
}
