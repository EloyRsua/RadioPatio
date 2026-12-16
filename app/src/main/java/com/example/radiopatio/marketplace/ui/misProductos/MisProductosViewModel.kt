package com.example.radiopatio.marketplace.ui.misProductos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.radiopatio.marketplace.data.MercadilloRepository
import com.example.radiopatio.marketplace.model.Producto
import com.example.radiopatio.usuarios.UserRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
/**
 * UIState inmutable para la pantalla de Mis Artículos
 */
data class MisProductosUiState(
    val productos: List<Producto> = emptyList(),
    val cargando: Boolean = true,
    val pestanaSeleccionada: Int = 0 // 0 = Ventas, 1 = Prestamos
) {
    val productosFiltrados: List<Producto>
        get() = if (pestanaSeleccionada == 0) {
            productos.filter { it.esParaComprar }
        } else {
            productos.filter { !it.esParaComprar }
        }
}

/**
 * Factoría para inyectar dependencias en MisProductosViewModel.
 */
class MisProductosViewModelFactory(
    private val mercadilloRepository: MercadilloRepository,
    private val userRepository: UserRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MisProductosViewModel(mercadilloRepository, userRepository) as T
    }
}

/**
 * ViewModel para gestionar los productos publicados por el usuario actual.
 * - Observa Room como Single Source of Truth reactivo.
 * - Sincroniza con Firestore al iniciar para funcionar aunque no se haya abierto el Mercadillo antes.
 */
class MisProductosViewModel(
    private val mercadilloRepository: MercadilloRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    var uiState by mutableStateOf(MisProductosUiState())
        private set

    val currentUid: String
        get() = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

    init {
        observarMisProductos()
        sincronizarProductosComunidad()
    }

    fun onPestanaSeleccionada(indice: Int) {
        uiState = uiState.copy(pestanaSeleccionada = indice)
    }

    /**
     * Observa Room y filtra los productos cuyo vendedor es el usuario logueado.
     */
    private fun observarMisProductos() {

        if(currentUid.isBlank()){
            uiState = uiState.copy(cargando = false)
            return
        }

        viewModelScope.launch {
            mercadilloRepository.observarProductos().collect{ todos ->
                val misProductos = todos.filter { it.vendedorUid == currentUid }
                uiState = uiState.copy(
                    productos = misProductos,
                    cargando = false
                )
            }
        }

    }

    /**
     * Sincroniza Firestore -> Room al entrar directamente desde el perfil.
     */
    private fun sincronizarProductosComunidad() {
        if (currentUid.isBlank()) return

        viewModelScope.launch {
            userRepository.observarUsuarioActual().collect { usuario ->
                val comId = usuario?.comunidadId.orEmpty()
                if (comId.isNotBlank()) {
                    try {
                        mercadilloRepository.actualizarProductos(comId)
                    } catch (_: Exception) {
                        // Si no hay conexión, se mantiene visible la caché local de Room
                    } finally {
                        uiState = uiState.copy(cargando = false)
                    }
                } else {
                    uiState = uiState.copy(cargando = false)
                }
            }
        }
    }

    /**
     * Elimina el anuncio delegando en el repositorio.
     */
    fun eliminarProducto(
        producto: Producto,
        onSuccess: () -> Unit = {}
    ) {
        if(producto.id.isBlank() || producto.comunidadId.isBlank()) return
        viewModelScope.launch {
            val resultado = mercadilloRepository.eliminarProducto(
                producto = producto,
                comunidadIdActual = producto.comunidadId
            )
            if(resultado.isSuccess){
                onSuccess()
            }
        }
    }
}
