package com.example.radiopatio.marketplace.ui.misCompras

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.radiopatio.marketplace.data.MercadilloRepository
import com.example.radiopatio.marketplace.model.EstadoProducto
import com.example.radiopatio.marketplace.model.Producto
import com.example.radiopatio.usuarios.UserRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

enum class FiltroMisCompras(val etiqueta: String){
    TODAS("Todas"),
    EN_CURSO("En curso"),
    FINALIZADAS("Finalizadas")
}

/**
 * UIState inmutable para la pantalla de Mis Compras
 */
data class MisComprasUiState(
    val compras: List<Producto> = emptyList(),
    val filtroSeleccionado: FiltroMisCompras = FiltroMisCompras.TODAS,
    val esAdmin: Boolean = false,
    val cargando: Boolean = true
) {
    val comprasFiltradas: List<Producto>
        get() = when(filtroSeleccionado) {
            FiltroMisCompras.TODAS -> compras
            FiltroMisCompras.EN_CURSO -> compras.filter {
                it.estado == EstadoProducto.EN_ENTREGA || it.estado == EstadoProducto.PRESTADO
            }
            FiltroMisCompras.FINALIZADAS -> compras.filter {
                it.estado == EstadoProducto.VENDIDO || it.estado == EstadoProducto.DEVUELTO
            }
        }
}

/**
 * Factoría para inyectar dependencias en MisComprasViewModel.
 */
class MisComprasViewModelFactory(
    private val mercadilloRepository: MercadilloRepository,
    private val userRepository: UserRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if(modelClass.isAssignableFrom(MisComprasViewModel::class.java)){
            return MisComprasViewModel(mercadilloRepository, userRepository) as T
        }
        throw IllegalArgumentException("Clase ViewModel desconocida: ${modelClass.name}")
    }
}

/**
 * ViewModel para gestionar los productos comprados por el usuario actual.
 */
class MisComprasViewModel(
    private val mercadilloRepository: MercadilloRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    var uiState by mutableStateOf(MisComprasUiState())
        private set

    val currentUid: String
        get() = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

    init {
        observarComprasDesdeRoom()
        sincronizarUsuarioYComunidad()
    }

    private fun observarComprasDesdeRoom() {
        viewModelScope.launch {
            mercadilloRepository.observarProductos().collect { todosLosProductos ->
                val uid = currentUid
                val misCompras = todosLosProductos
                    .filter { it.compradorUid.isNotBlank() && it.compradorUid == uid }
                    .sortedWith (
                        compareBy<Producto>{prioridadEstado(it.estado)}
                            .thenByDescending { it.fechaCreacion }
                    )

                uiState = uiState.copy(
                    compras = misCompras,
                    cargando = false
                )
            }
        }
    }

    private fun sincronizarUsuarioYComunidad(){
        viewModelScope.launch {
            userRepository.observarUsuarioActual().collect{ usuario ->
                val comId = usuario?.comunidadId.orEmpty()
                uiState = uiState.copy(esAdmin = usuario?.esAdministradorFincas == true)

                if(comId.isNotBlank()){
                    try{
                        mercadilloRepository.actualizarProductos(comId)
                    } catch (_: Exception){
                        // si la red falla, se mantiene visible la caché local de room
                    } finally {
                        uiState = uiState.copy(cargando = false)
                    }
                } else {
                    uiState = uiState.copy(cargando = false)
                }
            }
        }
    }

    fun onFiltroChange(nuevoFiltro: FiltroMisCompras){
        uiState = uiState.copy(filtroSeleccionado = nuevoFiltro)
    }

    fun toggleFavorito(producto: Producto){
        if(uiState.esAdmin) return
        val uid = currentUid
        if(uid.isBlank() || producto.id.isBlank() || producto.comunidadId.isBlank()) return
        viewModelScope.launch {
            mercadilloRepository.toggleMeGustaProducto(
                comunidadId = producto.comunidadId,
                productoId = producto.id,
                usuarioUid = uid
            )
        }
    }

    private fun prioridadEstado(estado: EstadoProducto): Int = when (estado) {
        EstadoProducto.EN_ENTREGA -> 0
        EstadoProducto.PRESTADO -> 1
        EstadoProducto.VENDIDO -> 2
        EstadoProducto.DEVUELTO -> 3
        else -> 4
    }
}