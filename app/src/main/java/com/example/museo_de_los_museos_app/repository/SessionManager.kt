package com.example.museo_de_los_museos_app.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.museo_de_los_museos_app.model.Rol
import com.example.museo_de_los_museos_app.model.User
import com.example.museo_de_los_museos_app.repository.usuarios
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Usuario activo y su rol. Toda consulta de datos propios del usuario (favoritos, carrito,
 * historial, notificaciones, historial QR) se filtra por [userId].
 *
 * La sesión se guarda en DataStore ("sesion_user_id"), así que sigue activa al cerrar y abrir la app.
 * MainActivity llama a [init] y [restaurar] al iniciar.
 */
object SessionManager {
    private val _usuarioActual = MutableStateFlow<User?>(null)
    val usuarioActual: StateFlow<User?> = _usuarioActual.asStateFlow()

    val userId: String? get() = _usuarioActual.value?.id
    val rol: Rol? get() = _usuarioActual.value?.rol

    /** Token JWT de la sesión: ClienteHttp lo agrega a cada petición a los microservicios. */
    @Volatile
    var token: String? = null
        private set

    private val claveSesion = stringPreferencesKey("sesion_user_id")
    private val claveToken = stringPreferencesKey("sesion_token")
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var contexto: Context? = null

    fun init(context: Context) {
        contexto = context.applicationContext
    }

    /** Recupera la sesión: valida el token con ms-usuarios; si expiró o es inválido, cierra sesión. */
    fun restaurar() {
        val ctx = contexto ?: return
        alcance.launch {
            val preferencias = ctx.dataStore.data.first()
            val id = preferencias[claveSesion] ?: return@launch
            val tokenGuardado = preferencias[claveToken]
            if (tokenGuardado.isNullOrBlank()) {
                cerrarSesion()
                return@launch
            }
            token = tokenGuardado
            Repositorios.auth.restaurarSesion()
                .onSuccess { usuario ->
                    Repositorios.usuarios.guardarLocal(usuario)
                    _usuarioActual.value = usuario
                }
                .onFailure { cerrarSesion() }
        }
    }

    fun iniciarSesion(usuario: User, tokenNuevo: String? = null) {
        token = tokenNuevo
        _usuarioActual.value = usuario
        guardar(usuario.id, tokenNuevo)
    }

    fun cerrarSesion() {
        token = null
        _usuarioActual.value = null
        guardar(null, null)
    }

    /** Actualiza en memoria el usuario activo (por ejemplo tras editar el perfil). */
    fun actualizarUsuarioActual(usuario: User) {
        if (_usuarioActual.value?.id == usuario.id) _usuarioActual.value = usuario
    }

    private fun guardar(id: String?, tokenNuevo: String?) {
        val ctx = contexto ?: return
        alcance.launch {
            ctx.dataStore.edit { preferencias ->
                if (id == null) preferencias.remove(claveSesion) else preferencias[claveSesion] = id
                if (tokenNuevo == null) preferencias.remove(claveToken) else preferencias[claveToken] = tokenNuevo
            }
        }
    }
}
