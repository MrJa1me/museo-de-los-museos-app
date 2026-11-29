package com.example.museo_de_los_museos_app.viewmodel.detallemuseo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.museo_de_los_museos_app.domain.ValidadorFichaMuseo
import com.example.museo_de_los_museos_app.model.ClasificacionMuseo
import com.example.museo_de_los_museos_app.model.Museum
import com.example.museo_de_los_museos_app.model.Rol
import com.example.museo_de_los_museos_app.remote.aErrorRemoto
import com.example.museo_de_los_museos_app.repository.FavoriteRepository
import com.example.museo_de_los_museos_app.repository.MuseumRepository
import com.example.museo_de_los_museos_app.repository.Repositorios
import com.example.museo_de_los_museos_app.repository.SessionManager
import com.example.museo_de_los_museos_app.repository.favoritos
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import android.net.Uri

/**
 * Detalle del museo (P3): favorito por usuario, enlace al recorrido virtual y,
 * para el Investigador, el formulario para crear o editar la ficha. Toda la validación vive aquí.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DetalleMuseoViewModel(
    private val museos: MuseumRepository = Repositorios.museos,
    private val favoritos: FavoriteRepository = Repositorios.favoritos
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetalleMuseoUiState())
    val uiState: StateFlow<DetalleMuseoUiState> = _uiState.asStateFlow()

    private var museoId: String? = null

    /** La pantalla lo llama con el id de la ruta. Si ya se cargó ese id, no hace nada (ej. al girar el teléfono). */
    fun cargar(id: String) {
        if (museoId == id) return
        museoId = id
        val esNuevo = id == ID_NUEVO
        _uiState.update { it.copy(esNuevo = esNuevo, editando = esNuevo, cargando = !esNuevo) }

        val favoritosDelUsuario = SessionManager.usuarioActual.flatMapLatest { usuario ->
            if (usuario == null) flowOf(emptySet()) else favoritos.observar(usuario.id)
        }
        viewModelScope.launch {
            combine(museos.museos, favoritosDelUsuario, SessionManager.usuarioActual) { lista, favs, usuario ->
                Triple(lista, favs, usuario)
            }.collect { (lista, favs, usuario) ->
                val museo = lista.firstOrNull { it.id == id }
                _uiState.update {
                    it.copy(
                        museo = museo,
                        // Con Room la lista llega vacía al inicio: solo es "no encontrado" si ya hay datos.
                        cargando = !esNuevo && museo == null && lista.isEmpty(),
                        noEncontrado = !esNuevo && museo == null && lista.isNotEmpty(),
                        esFavorito = id in favs,
                        esInvestigador = usuario?.rol == Rol.INVESTIGADOR,
                        esAdministrador = usuario?.rol == Rol.ADMINISTRADOR
                    )
                }
            }
        }
    }

    // ---------- Favoritos ----------

    fun alternarFavorito() {
        val id = museoId ?: return
        val userId = SessionManager.userId
        if (userId == null) {
            _uiState.update { it.copy(mensaje = MensajeDetalle.SIN_SESION) }
            return
        }
        val eraFavorito = _uiState.value.esFavorito
        _uiState.update {
            it.copy(mensaje = if (eraFavorito) MensajeDetalle.FAVORITO_QUITADO else MensajeDetalle.FAVORITO_AGREGADO)
        }
        viewModelScope.launch { favoritos.alternar(userId, id) }
    }

    fun onMensajeMostrado() {
        _uiState.update { it.copy(mensaje = null) }
    }

    // ---------- Formulario de ficha (solo Investigador) ----------

    fun onEditar() {
        val museo = _uiState.value.museo ?: return
        if (!_uiState.value.esInvestigador) return
        _uiState.update {
            it.copy(
                editando = true,
                fichaGuardada = false,
                intentoEnvio = false,
                errores = ErroresFicha(),
                formulario = FormularioFicha(
                    nombre = museo.nombre,
                    pais = museo.pais,
                    ciudad = museo.ciudad,
                    latitud = museo.latitud.toString(),
                    longitud = museo.longitud.toString(),
                    clasificacion = museo.clasificacion,
                    descripcion = museo.descripcion,
                    enlace = museo.enlace,
                    imagen = museo.imagen
                )
            )
        }
    }

    fun onCancelarEdicion() {
        _uiState.update { if (it.esNuevo) it.copy(cerrar = true) else it.copy(editando = false, intentoEnvio = false) }
    }

    fun onNombreChange(valor: String) = actualizarFormulario { copy(nombre = valor) }
    fun onPaisChange(valor: String) = actualizarFormulario { copy(pais = valor) }
    fun onCiudadChange(valor: String) = actualizarFormulario { copy(ciudad = valor) }
    fun onLatitudChange(valor: String) = actualizarFormulario { copy(latitud = valor) }
    fun onLongitudChange(valor: String) = actualizarFormulario { copy(longitud = valor) }
    fun onClasificacionChange(valor: ClasificacionMuseo) = actualizarFormulario { copy(clasificacion = valor) }
    fun onDescripcionChange(valor: String) = actualizarFormulario { copy(descripcion = valor) }
    fun onEnlaceChange(valor: String) = actualizarFormulario { copy(enlace = valor) }
    fun onImagenElegida(uri: Uri?) {
        if (uri != null) actualizarFormulario { copy(imagen = uri.toString()) }
    }

    private fun actualizarFormulario(cambio: FormularioFicha.() -> FormularioFicha) {
        _uiState.update { actual ->
            val formulario = actual.formulario.cambio()
            actual.copy(
                formulario = formulario,
                fichaGuardada = false,
                errores = if (actual.intentoEnvio) validar(formulario) else actual.errores
            )
        }
    }

    private fun validar(formulario: FormularioFicha) = ErroresFicha(
        nombre = ValidadorFichaMuseo.nombre(formulario.nombre),
        pais = ValidadorFichaMuseo.lugar(formulario.pais),
        ciudad = ValidadorFichaMuseo.lugar(formulario.ciudad),
        latitud = ValidadorFichaMuseo.latitud(formulario.latitud),
        longitud = ValidadorFichaMuseo.longitud(formulario.longitud),
        descripcion = ValidadorFichaMuseo.descripcion(formulario.descripcion),
        enlace = ValidadorFichaMuseo.enlace(formulario.enlace)
    )

    fun guardar() {
        val actual = _uiState.value
        if (actual.guardando || !actual.esInvestigador) return

        val errores = validar(actual.formulario)
        _uiState.update { it.copy(intentoEnvio = true, errores = errores) }
        if (errores.hayErrores) return

        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, errorRemoto = null) }

            val formulario = actual.formulario
            // Foto recién elegida en la galería (file:...): se sube DESPUÉS de guardar la ficha, cuando ya tiene id
            val fotoNueva = formulario.imagen.takeIf { it.startsWith("file:") }
            val datos = Museum(
                id = actual.museo?.id.orEmpty(),
                nombre = formulario.nombre.trim(),
                pais = formulario.pais.trim(),
                ciudad = formulario.ciudad.trim(),
                latitud = ValidadorFichaMuseo.convertirDecimal(formulario.latitud) ?: 0.0,
                longitud = ValidadorFichaMuseo.convertirDecimal(formulario.longitud) ?: 0.0,
                clasificacion = formulario.clasificacion,
                descripcion = formulario.descripcion.trim(),
                enlace = formulario.enlace.trim(),
                // Al servidor nunca se manda una ruta del teléfono: se deja la imagen que ya tenía
                imagen = if (fotoNueva != null) actual.museo?.imagen.orEmpty() else formulario.imagen
            )
            // Ficha nueva: POST (el servidor asigna el id y la deja pendiente).
            // Edición: PUT conservando el proyecto y el estado de publicación.
            val existente = actual.museo
            val guardado = if (existente == null) {
                museos.crear(datos)
            } else {
                museos.actualizar(datos.copy(proyecto = existente.proyecto, publicado = existente.publicado))
            }
            // POST /api/museos/{id}/imagen solo si se eligió una foto nueva
            val resultado = guardado.fold(
                onSuccess = { museo ->
                    if (fotoNueva == null) Result.success(museo)
                    else museos.subirImagen(museo.id, File(fotoNueva.removePrefix("file://")))
                },
                onFailure = { Result.failure(it) }
            )

            resultado
                .onSuccess {
                    _uiState.update { estado ->
                        estado.copy(guardando = false, editando = estado.esNuevo, fichaGuardada = true, cerrar = estado.esNuevo)
                    }
                }
                .onFailure { error ->
                    // El formulario queda abierto con lo escrito, para reintentar
                    _uiState.update { it.copy(guardando = false, errorRemoto = error.aErrorRemoto()) }
                }
        }
    }

    // ---------- Eliminar ficha (Investigador o Administrador) ----------

    fun onSolicitarEliminacion() {
        if (_uiState.value.puedeEliminar) _uiState.update { it.copy(confirmandoEliminacion = true) }
    }

    fun onCancelarEliminacion() {
        _uiState.update { it.copy(confirmandoEliminacion = false) }
    }

    fun confirmarEliminacion() {
        val estado = _uiState.value
        val id = estado.museo?.id ?: return
        if (!estado.puedeEliminar || estado.eliminando) return
        _uiState.update { it.copy(confirmandoEliminacion = false, eliminando = true, errorRemoto = null) }
        viewModelScope.launch {
            museos.eliminar(id)
                .onSuccess { _uiState.update { it.copy(eliminando = false, cerrar = true) } }
                .onFailure { error -> _uiState.update { it.copy(eliminando = false, errorRemoto = error.aErrorRemoto()) } }
        }
    }

    fun onErrorMostrado() {
        _uiState.update { it.copy(errorRemoto = null) }
    }

    companion object {
        /** Id especial de la ruta para crear una ficha nueva:  Routes.DetalleMuseo.crear(ID_NUEVO) */
        const val ID_NUEVO = "nuevo"
    }
}
