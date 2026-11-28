package com.example.museo_de_los_museos_app.repository


import com.example.museo_de_los_museos_app.model.User



interface UserRepository {
    suspend fun obtenerTodos(): List<User>
    suspend fun registrar(usuario: User)
    suspend fun actualizar(usuario: User)

    /** Copia local del usuario que inició sesión (conserva la foto de perfil que ya tenía en el teléfono). */
    suspend fun guardarLocal(usuario: User)

    suspend fun buscarPorCorreo(correo: String): User? =
        obtenerTodos().firstOrNull { it.correo.equals(correo.trim(), ignoreCase = true) }
}
