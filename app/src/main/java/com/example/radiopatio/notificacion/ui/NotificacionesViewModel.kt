package com.example.radiopatio.notificacion.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.radiopatio.notificacion.data.NotificacionesRepository
import com.example.radiopatio.notificacion.model.Notificacion
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

data class NotificacionesUiState(
    val cargando: Boolean = true,
    val notificaciones: List<Notificacion> = emptyList(),
    val errorMensaje: String? = null
)

/**
 * Factoría para inyectar dependencias en NotificacionesViewModel.
 */
class NotificacionesViewModelFactory(
    private val notificacionesRepository: NotificacionesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NotificacionesViewModel::class.java)) {
            return NotificacionesViewModel(notificacionesRepository) as T
        }
        throw IllegalArgumentException("Clase ViewModel desconocida: ${modelClass.name}")
    }
}

/**
 * ViewModel de Notificaciones.
 */
class NotificacionesViewModel(
    private val notificacionesRepository: NotificacionesRepository
) : ViewModel() {
    var uiState by mutableStateOf(NotificacionesUiState())
        private set

    init {
        observarNotificaciones()
    }

    private fun observarNotificaciones(){
        val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        if (uid.isBlank()) {
            uiState = uiState.copy(cargando = false)
            return
        }

        viewModelScope.launch {
            notificacionesRepository.observarNotificacionesUsuario(
                usuarioUid = uid,
                onError = { mensaje ->
                    uiState = uiState.copy(
                        cargando = false,
                        errorMensaje = mensaje
                    )
                }
            ).collect { lista ->
                uiState = uiState.copy(
                    cargando = false,
                    notificaciones = lista
                )
            }
        }
    }

    fun limpiarError() {
        uiState = uiState.copy(errorMensaje = null)
    }

    fun marcarComoLeida(notificacionId: String) {
        if (notificacionId.isBlank()) return

        viewModelScope.launch {
            notificacionesRepository.marcarComoLeida(notificacionId)
                .onFailure { e->
                    uiState = uiState.copy(
                        errorMensaje = e.localizedMessage ?: "No se pudo marcar la notificación como leída."
                    )
                }
        }
    }


    fun marcarTodasComoLeidas() {
        val idsNoLeidas = uiState.notificaciones
            .filter { !it.leida && it.id.isNotBlank() }
            .map { it.id }

        if (idsNoLeidas.isEmpty()) return

        viewModelScope.launch {
            notificacionesRepository.marcarTodasComoLeidas(idsNoLeidas)
                .onFailure { e ->
                    uiState = uiState.copy(
                        errorMensaje = e.localizedMessage ?: "No se pudieron marcar las notificaciones como leídas."
                    )
                }
        }
    }
}