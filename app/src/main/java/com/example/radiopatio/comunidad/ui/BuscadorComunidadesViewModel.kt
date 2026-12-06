package com.example.radiopatio.comunidad.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.radiopatio.comunidad.data.ComunidadRepository
import com.example.radiopatio.comunidad.model.Comunidad
import com.example.radiopatio.informacionUsuario.model.Usuario
import com.example.radiopatio.usuarios.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Normalizer

enum class OrdenComunidad(val etiqueta: String) {
    RELEVANCIA("Relevancia"),
    MAS_VECINOS("Más vecinos"),
    NOMBRE_AZ("Nombre A-Z")
}

/**
 * Estado inmutable del buscador unificado de comunidades (registro y cambio de comunidad).
 */
data class BuscadorComunidadesUiState(
    val comunidadesTotales: List<Comunidad> = emptyList(),
    val comunidadActualId: String = "",
    val usuarioActual: Usuario? = null,
    val textoBusqueda: String = "",
    val tipoSeleccionado: String = "Todos",
    val ciudadSeleccionada: String = "Todas",
    val ordenSeleccionado: OrdenComunidad = OrdenComunidad.RELEVANCIA,
    val cargando: Boolean = true,
    val procesando: Boolean = false,
    val mensajeExito: String? = null,
    val errorMensaje: String? = null
) {
    fun puedeCrearComunidad(
        modoRegistro: Boolean,
        esAdministradorRegistro: Boolean
    ): Boolean {
        return if (modoRegistro) {
            esAdministradorRegistro
        } else {
            usuarioActual?.esAdministradorFincas == true
        }
    }

    val tiposDisponibles: List<String>
        get() = listOf("Todos") + Comunidad.TIPOS_COMUNIDAD

    val ciudadesDisponibles: List<String>
        get() {
            val ciudades = comunidadesTotales
                .map { it.ciudad.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { normalizarTexto(it) }
                .sortedBy { normalizarTexto(it) }
            return listOf("Todas") + ciudades
        }

    val cantidadFiltrosActivos: Int
        get() = listOf(
            tipoSeleccionado != "Todos",
            ciudadSeleccionada != "Todas",
            ordenSeleccionado != OrdenComunidad.RELEVANCIA
        ).count { it }

    val hayFiltrosActivos: Boolean
        get() = textoBusqueda.isNotBlank() || cantidadFiltrosActivos > 0

    val comunidadesFiltradas: List<Comunidad>
        get() = filtrarYOrdenarComunidades(
            comunidades = comunidadesTotales,
            textoBusqueda = textoBusqueda,
            tipoSeleccionado = tipoSeleccionado,
            ciudadSeleccionada = ciudadSeleccionada,
            ordenSeleccionado = ordenSeleccionado
        )
}

internal fun normalizarTexto(texto: String): String {
    val descompuesto = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
    return Regex("\\p{InCombiningDiacriticalMarks}+")
        .replace(descompuesto, "")
        .lowercase()
}

/**
 * Motor puro de búsqueda directa por código, multipalabra insensible a tildes,
 * filtrado y ordenación de comunidades.
 */
fun filtrarYOrdenarComunidades(
    comunidades: List<Comunidad>,
    textoBusqueda: String,
    tipoSeleccionado: String = "Todos",
    ciudadSeleccionada: String = "Todas",
    ordenSeleccionado: OrdenComunidad = OrdenComunidad.RELEVANCIA
): List<Comunidad> {
    val consultaNorm = normalizarTexto(textoBusqueda)
    val tokens = consultaNorm.split(Regex("\\s+")).filter { it.isNotBlank() }
    val tipoNorm = normalizarTexto(tipoSeleccionado)
    val ciudadNorm = normalizarTexto(ciudadSeleccionada)

    val filtradas = comunidades.filter { com ->
        if (com.coincideConCodigoDirecto(textoBusqueda)) {
            return@filter true
        }

        val tipoComunidad = Comunidad.normalizarTipo(com.tipo)
        val coincideTipo = tipoSeleccionado == "Todos" ||
            normalizarTexto(tipoComunidad) == tipoNorm
        val coincideCiudad = ciudadSeleccionada == "Todas" ||
            normalizarTexto(com.ciudad) == ciudadNorm

        val coincideTexto = if (tokens.isEmpty()) {
            true
        } else {
            val textoIndexado = normalizarTexto(
                listOf(
                    com.nombre,
                    com.codigoCompartible,
                    com.direccion,
                    com.ciudad,
                    com.codigoPostal,
                    tipoComunidad,
                    com.descripcion
                ).joinToString(" ")
            )
            tokens.all { token -> textoIndexado.contains(token) }
        }

        coincideTipo && coincideCiudad && coincideTexto
    }

    return when (ordenSeleccionado) {
        OrdenComunidad.RELEVANCIA -> {
            if (tokens.isEmpty()) {
                filtradas.sortedWith(
                    compareByDescending<Comunidad> { it.totalVecinos }
                        .thenBy { normalizarTexto(it.nombre) }
                )
            } else {
                filtradas.sortedWith(
                    compareByDescending<Comunidad> { puntuarRelevancia(it, textoBusqueda, consultaNorm, tokens) }
                        .thenByDescending { it.totalVecinos }
                        .thenBy { normalizarTexto(it.nombre) }
                )
            }
        }
        OrdenComunidad.MAS_VECINOS -> filtradas.sortedWith(
            compareByDescending<Comunidad> { it.totalVecinos }
                .thenBy { normalizarTexto(it.nombre) }
        )
        OrdenComunidad.NOMBRE_AZ -> filtradas.sortedBy { normalizarTexto(it.nombre) }
    }
}

private fun puntuarRelevancia(
    comunidad: Comunidad,
    consultaCruda: String,
    consultaCompleta: String,
    tokens: List<String>
): Int {
    if (comunidad.coincideConCodigoDirecto(consultaCruda)) return 1000

    val codigoNorm = normalizarTexto(comunidad.codigoCompartible)
    val nombre = normalizarTexto(comunidad.nombre)
    val direccion = normalizarTexto(comunidad.direccion)
    val ciudad = normalizarTexto(comunidad.ciudad)
    val cp = normalizarTexto(comunidad.codigoPostal)

    var puntos = 0
    if (codigoNorm.isNotBlank() && codigoNorm.startsWith(consultaCompleta)) puntos += 250
    if (nombre == consultaCompleta) puntos += 100
    if (nombre.startsWith(consultaCompleta)) puntos += 60
    if (nombre.contains(consultaCompleta)) puntos += 40
    if (cp == consultaCompleta) puntos += 35

    tokens.forEach { token ->
        if (codigoNorm.contains(token)) puntos += 30
        if (nombre.contains(token)) puntos += 20
        if (direccion.contains(token)) puntos += 12
        if (ciudad.contains(token)) puntos += 10
        if (cp.contains(token)) puntos += 10
    }
    return puntos
}

class BuscadorComunidadesViewModelFactory(
    private val comunidadRepository: ComunidadRepository,
    private val userRepository: UserRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BuscadorComunidadesViewModel::class.java)) {
            return BuscadorComunidadesViewModel(comunidadRepository, userRepository) as T
        }
        throw IllegalArgumentException("Clase ViewModel desconocida: ${modelClass.name}")
    }
}

class BuscadorComunidadesViewModel(
    private val comunidadRepository: ComunidadRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BuscadorComunidadesUiState())
    val uiState: StateFlow<BuscadorComunidadesUiState> = _uiState.asStateFlow()

    init {
        observarComunidadesYUsuario()
    }

    private fun observarComunidadesYUsuario() {
        viewModelScope.launch {
            combine(
                comunidadRepository.observarComunidades(),
                userRepository.observarUsuarioActual()
            ) { comunidades, usuario ->
                Pair(comunidades, usuario)
            }.collect { (comunidades, usuario) ->
                _uiState.update { actual ->
                    actual.copy(
                        comunidadesTotales = comunidades,
                        usuarioActual = usuario,
                        comunidadActualId = usuario?.comunidadId.orEmpty(),
                        cargando = false
                    )
                }
            }
        }
    }

    fun onTextoBusquedaChange(nuevoTexto: String) {
        _uiState.update { it.copy(textoBusqueda = nuevoTexto) }
    }

    fun onTipoSeleccionadoChange(tipo: String) {
        _uiState.update { it.copy(tipoSeleccionado = tipo) }
    }

    fun onCiudadSeleccionadaChange(ciudad: String) {
        _uiState.update { it.copy(ciudadSeleccionada = ciudad) }
    }

    fun onOrdenSeleccionadoChange(orden: OrdenComunidad) {
        _uiState.update { it.copy(ordenSeleccionado = orden) }
    }

    fun onLimpiarFiltros() {
        _uiState.update {
            it.copy(
                textoBusqueda = "",
                tipoSeleccionado = "Todos",
                ciudadSeleccionada = "Todas",
                ordenSeleccionado = OrdenComunidad.RELEVANCIA
            )
        }
    }

    fun onLimpiarError() {
        _uiState.update { it.copy(errorMensaje = null) }
    }

    fun onLimpiarMensajeExito() {
        _uiState.update { it.copy(mensajeExito = null) }
    }

    fun onUnirseAComunidad(comunidad: Comunidad, onExito: () -> Unit) {
        val usuario = _uiState.value.usuarioActual
        viewModelScope.launch {
            _uiState.update { it.copy(procesando = true, errorMensaje = null, mensajeExito = null) }

            if (usuario?.esAdministradorFincas == true) {
                if (usuario.perteneceAComunidad(comunidad.id) || comunidad.administradorUid == usuario.uid) {
                    val cambio = userRepository.cambiarComunidadActivaAdministrador(comunidad)
                    if (cambio.isSuccess) {
                        _uiState.update { it.copy(procesando = false) }
                        onExito()
                    } else {
                        _uiState.update {
                            it.copy(
                                procesando = false,
                                errorMensaje = cambio.exceptionOrNull()?.localizedMessage
                                    ?: "No se pudo cambiar a la comunidad seleccionada."
                            )
                        }
                    }
                    return@launch
                }

                if (comunidad.administradorUid.isBlank()) {
                    val union = userRepository.unirseComoAdministradorAComunidadSinAdmin(comunidad.id)
                    if (union.isSuccess) {
                        _uiState.update { it.copy(procesando = false) }
                        onExito()
                    } else {
                        _uiState.update {
                            it.copy(
                                procesando = false,
                                errorMensaje = union.exceptionOrNull()?.localizedMessage
                                    ?: "No se pudo asignar la administración."
                            )
                        }
                    }
                    return@launch
                }

                val solicitud = comunidadRepository.solicitarTraspasoAdmin(comunidad.id, usuario)
                _uiState.update {
                    if (solicitud.isSuccess) {
                        it.copy(
                            procesando = false,
                            mensajeExito = "Solicitud enviada al administrador de ${comunidad.nombre}. Podrás acceder cuando acepte el traspaso."
                        )
                    } else {
                        it.copy(
                            procesando = false,
                            errorMensaje = solicitud.exceptionOrNull()?.localizedMessage
                                ?: "No se pudo enviar la solicitud de administración."
                        )
                    }
                }
                return@launch
            }

            if (usuario != null && usuario.perteneceAComunidad(comunidad.id)) {
                _uiState.update { it.copy(procesando = false) }
                onExito()
                return@launch
            }

            onSolicitarIngresoVecinoInternal(comunidad, viviendaIndicada = usuario?.vivienda.orEmpty())
        }
    }

    fun onSolicitarIngresoVecino(
        comunidad: Comunidad,
        viviendaIndicada: String,
        onEnviada: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(procesando = true, errorMensaje = null, mensajeExito = null) }
            val exito = onSolicitarIngresoVecinoInternal(comunidad, viviendaIndicada)
            if (exito) {
                onEnviada()
            }
        }
    }

    private suspend fun onSolicitarIngresoVecinoInternal(
        comunidad: Comunidad,
        viviendaIndicada: String
    ): Boolean {
        val usuario = _uiState.value.usuarioActual
        if (usuario == null || usuario.uid.isBlank()) {
            _uiState.update {
                it.copy(
                    procesando = false,
                    errorMensaje = "Debes iniciar sesión para solicitar el ingreso."
                )
            }
            return false
        }
        if (usuario.esAdministradorFincas) {
            _uiState.update {
                it.copy(
                    procesando = false,
                    errorMensaje = "Las cuentas de administrador usan solicitudes de traspaso."
                )
            }
            return false
        }

        val solicitud = comunidadRepository.solicitarIngresoVecino(
            comunidadId = comunidad.id,
            solicitante = usuario,
            viviendaIndicada = viviendaIndicada
        )
        return if (solicitud.isSuccess) {
            _uiState.update {
                it.copy(
                    procesando = false,
                    mensajeExito = "Solicitud enviada al administrador de ${comunidad.nombre}. No formarás parte hasta que la apruebe."
                )
            }
            true
        } else {
            _uiState.update {
                it.copy(
                    procesando = false,
                    errorMensaje = solicitud.exceptionOrNull()?.localizedMessage
                        ?: "No se pudo enviar la solicitud de ingreso."
                )
            }
            false
        }
    }

    fun onCrearYUnirseAComunidad(
        nombre: String,
        direccion: String,
        ciudad: String,
        codigoPostal: String,
        tipo: String,
        numeroPisos: Int = 0,
        descripcion: String,
        onExito: () -> Unit
    ) {
        val usuario = _uiState.value.usuarioActual
        if (usuario?.esAdministradorFincas != true) {
            _uiState.update {
                it.copy(errorMensaje = "Solo los administradores de fincas pueden crear comunidades.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(procesando = true, errorMensaje = null) }
            val uid = usuario.uid.ifBlank { userRepository.getCurrentUserData().getOrNull()?.uid.orEmpty() }
            val creacion = comunidadRepository.crearComunidad(
                nombre = nombre,
                direccion = direccion,
                ciudad = ciudad,
                codigoPostal = codigoPostal,
                descripcion = descripcion,
                tipo = tipo,
                numeroPisos = numeroPisos,
                createdByUid = uid,
                creadorEsAdministrador = true
            )

            creacion.onSuccess { nuevaComunidad ->
                val asignacion = userRepository.asignarComunidadCreadaAdministrador(nuevaComunidad)
                if (asignacion.isSuccess) {
                    _uiState.update { it.copy(procesando = false) }
                    onExito()
                } else {
                    _uiState.update {
                        it.copy(
                            procesando = false,
                            errorMensaje = asignacion.exceptionOrNull()?.localizedMessage
                                ?: "Comunidad creada, pero no se pudo asignar al administrador."
                        )
                    }
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        procesando = false,
                        errorMensaje = error.localizedMessage ?: "No se pudo crear la comunidad."
                    )
                }
            }
        }
    }
}
