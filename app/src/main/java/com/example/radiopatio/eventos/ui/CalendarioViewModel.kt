package com.example.radiopatio.eventos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.radiopatio.comunidad.data.ComunidadRepository
import com.example.radiopatio.eventos.data.CalendarioRepository
import com.example.radiopatio.eventos.model.CategoriaEvento
import com.example.radiopatio.eventos.model.Evento
import com.example.radiopatio.informacionUsuario.model.Usuario
import com.example.radiopatio.usuarios.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/**
 * UiState inmutable para la pantalla del Calendario de Eventos.
 * Agrupa todos los datos observables y aplica filtrado multi-inquilino obligatorio.
 */
data class CalendarioUiState(
    val mesActual: YearMonth = YearMonth.now(),
    val fechaHoy: LocalDate = LocalDate.now(),
    val diaSeleccionado: LocalDate? = null,
    val categoriaSeleccionada: CategoriaEvento = CategoriaEvento.TODOS,
    val comunidadActualId: String = "",
    val comunidadNombre: String = "",
    val usuarioActual: Usuario? = null,
    val listaEventos: List<Evento> = emptyList(),
    val mostrarDialogoNuevoEvento: Boolean = false,
    val creandoEvento: Boolean = false,
    val cargando: Boolean = true,
    val errorMensaje: String? = null
) {
    val eventosFiltrados: List<Evento>
        get() = listaEventos.filter { evento ->
            val coincideComunidad = comunidadActualId.isNotBlank() &&
                evento.comunidadId == comunidadActualId
            val coincideMes = YearMonth.from(evento.fecha) == mesActual
            val coincideDia = diaSeleccionado == null || evento.fecha == diaSeleccionado
            val coincideCategoria = categoriaSeleccionada == CategoriaEvento.TODOS ||
                evento.categoria == categoriaSeleccionada
            coincideComunidad && coincideMes && coincideDia && coincideCategoria
        }.sortedBy { it.fecha }

    val diasConEventos: Map<Int, List<Evento>>
        get() = listaEventos
            .filter {
                comunidadActualId.isNotBlank() &&
                    it.comunidadId == comunidadActualId &&
                    YearMonth.from(it.fecha) == mesActual
            }
            .groupBy { it.fecha.dayOfMonth }
}

class CalendarioViewModelFactory(
    private val userRepository: UserRepository,
    private val calendarioRepository: CalendarioRepository,
    private val comunidadRepository: ComunidadRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CalendarioViewModel::class.java)) {
            return CalendarioViewModel(userRepository, calendarioRepository, comunidadRepository) as T
        }
        throw IllegalArgumentException("Clase ViewModel desconocida: ${modelClass.name}")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarioViewModel(
    private val userRepository: UserRepository,
    private val calendarioRepository: CalendarioRepository,
    private val comunidadRepository: ComunidadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarioUiState())
    val uiState: StateFlow<CalendarioUiState> = _uiState.asStateFlow()

    init {
        observarCalendarioEnTiempoReal()
    }

    private fun observarCalendarioEnTiempoReal() {
        viewModelScope.launch {
            userRepository.observarUsuarioActual()
                .flatMapLatest { usuario ->
                    val comId = usuario?.comunidadId.orEmpty()
                    val uid = usuario?.uid.orEmpty()
                    if (comId.isBlank()) {
                        flowOf(Triple<Usuario?, String, List<Evento>>(usuario, "", emptyList()))
                    } else {
                        combine(
                            comunidadRepository.observarComunidadPorId(comId),
                            calendarioRepository.observarEventosDeComunidad(comId, uid) { mensaje ->
                                _uiState.update { it.copy(errorMensaje = mensaje) }
                            }
                        ) { comunidad, eventos ->
                            val nombreCom = comunidad?.nombre?.takeIf { it.isNotBlank() }
                                ?: usuario?.comunidadNombre
                                ?: ""
                            Triple(usuario, nombreCom, eventos)
                        }
                    }
                }
                .collect { (usuario, nombreCom, eventos) ->
                    val comId = usuario?.comunidadId.orEmpty()
                    _uiState.update { actual ->
                        actual.copy(
                            comunidadActualId = comId,
                            comunidadNombre = nombreCom,
                            usuarioActual = usuario,
                            listaEventos = eventos.filter { comId.isNotBlank() && it.comunidadId == comId },
                            cargando = false
                        )
                    }
                }
        }
    }

    fun onMesAnterior() {
        _uiState.update { it.copy(mesActual = it.mesActual.minusMonths(1)) }
    }

    fun onMesSiguiente() {
        _uiState.update { it.copy(mesActual = it.mesActual.plusMonths(1)) }
    }

    fun onIrAHoy() {
        val hoy = LocalDate.now()
        _uiState.update {
            it.copy(
                fechaHoy = hoy,
                mesActual = YearMonth.from(hoy),
                diaSeleccionado = hoy
            )
        }
    }

    fun onSeleccionarDia(dia: LocalDate) {
        _uiState.update { actual ->
            val nuevoDia = if (actual.diaSeleccionado == dia) null else dia
            actual.copy(diaSeleccionado = nuevoDia)
        }
    }

    fun onLimpiarFiltroDia() {
        _uiState.update { it.copy(diaSeleccionado = null) }
    }

    fun onSeleccionarCategoria(categoria: CategoriaEvento) {
        _uiState.update { it.copy(categoriaSeleccionada = categoria) }
    }

    fun onAbrirDialogoNuevoEvento() {
        _uiState.update { it.copy(mostrarDialogoNuevoEvento = true, errorMensaje = null) }
    }

    fun onCerrarDialogoNuevoEvento() {
        _uiState.update { actual ->
            if (!actual.creandoEvento) {
                actual.copy(mostrarDialogoNuevoEvento = false, errorMensaje = null)
            } else {
                actual
            }
        }
    }

    fun onLimpiarError() {
        _uiState.update { it.copy(errorMensaje = null) }
    }

    fun onToggleAsistencia(eventoId: String) {
        val estadoActual = _uiState.value
        val comId = estadoActual.comunidadActualId
        val uid = estadoActual.usuarioActual?.uid.orEmpty()
        val evento = estadoActual.listaEventos.find { it.id == eventoId } ?: return
        if (comId.isBlank() || evento.comunidadId != comId || uid.isBlank()) return

        viewModelScope.launch {
            calendarioRepository.toggleAsistencia(evento, uid, comId)
        }
    }

    fun onToggleRecordatorio(eventoId: String) {
        val estadoActual = _uiState.value
        val comId = estadoActual.comunidadActualId
        val uid = estadoActual.usuarioActual?.uid.orEmpty()
        val evento = estadoActual.listaEventos.find { it.id == eventoId } ?: return
        if (comId.isBlank() || evento.comunidadId != comId || uid.isBlank()) return

        viewModelScope.launch {
            calendarioRepository.toggleRecordatorio(evento, uid, comId)
        }
    }

    fun onCrearEvento(nuevoEvento: Evento) {
        val estadoActual = _uiState.value
        if (estadoActual.creandoEvento) return
        val comId = estadoActual.comunidadActualId
        if (comId.isBlank()) {
            _uiState.update { it.copy(errorMensaje = "Debes pertenecer a una comunidad para crear eventos.") }
            return
        }
        val uid = estadoActual.usuarioActual?.uid.orEmpty()
        val organizadorNombre = estadoActual.usuarioActual?.nombre?.takeIf { it.isNotBlank() }
            ?: nuevoEvento.organizador

        val eventoConUsuario = nuevoEvento.copy(
            comunidadId = comId,
            creadorUid = uid,
            organizador = organizadorNombre
        )

        _uiState.update { it.copy(creandoEvento = true, errorMensaje = null) }
        viewModelScope.launch {
            val resultado = calendarioRepository.crearEvento(eventoConUsuario, comId, uid)
            _uiState.update { actual ->
                if (resultado.isSuccess) {
                    val enfocarDia = if (YearMonth.from(eventoConUsuario.fecha) == actual.mesActual) {
                        eventoConUsuario.fecha
                    } else {
                        actual.diaSeleccionado
                    }
                    actual.copy(
                        mostrarDialogoNuevoEvento = false,
                        creandoEvento = false,
                        diaSeleccionado = enfocarDia,
                        errorMensaje = null
                    )
                } else {
                    actual.copy(
                        creandoEvento = false,
                        errorMensaje = resultado.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo publicar el evento."
                    )
                }
            }
        }
    }
}
