package com.example.radiopatio.marketplace.ui.misFavoritos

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

data class MisFavoritosUiState(
    val favoritos: List<Producto> = emptyList(),
    val esAdmin: Boolean = false,
    val cargando: Boolean = true
)

class MisFavoritosViewModelFactory(
    private val mercadilloRepository: MercadilloRepository,
    private val userRepository: UserRepository = UserRepository()
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MisFavoritosViewModel(mercadilloRepository, userRepository) as T
    }
}

class MisFavoritosViewModel(
    private val mercadilloRepository: MercadilloRepository,
    private val userRepository: UserRepository = UserRepository()
) : ViewModel() {

    var uiState by mutableStateOf(MisFavoritosUiState())
        private set

    val currentUid: String
        get() = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

    init {
        observarFavoritos()
        observarUsuarioYSincronizar()
    }

    private fun observarUsuarioYSincronizar() {
        viewModelScope.launch {
            userRepository.observarUsuarioActual().collect { usuario ->
                val comId = usuario?.comunidadId.orEmpty()
                uiState = uiState.copy(esAdmin = usuario?.esAdministradorFincas == true)

                if (comId.isNotBlank()) {
                    try {
                        mercadilloRepository.actualizarProductos(comId)
                    } catch (_: Exception) {
                        // Si falla la red, se mantiene visible la caché local de Room
                    } finally {
                        uiState = uiState.copy(cargando = false)
                    }
                } else {
                    uiState = uiState.copy(cargando = false)
                }
            }
        }
    }

    private fun observarFavoritos() {
        viewModelScope.launch {
            mercadilloRepository.observarProductos().collect { todosLosProductos ->
                val soloFavoritos = todosLosProductos.filter {
                    it.esFavoritoDe(currentUid)
                }
                uiState = uiState.copy(
                    favoritos = soloFavoritos,
                    cargando = false
                )
            }
        }
    }

    fun toggleFavorito(producto: Producto) {
        if (uiState.esAdmin) return
        val uid = currentUid
        if (uid.isBlank() || producto.id.isBlank() || producto.comunidadId.isBlank()) return
        viewModelScope.launch {
            mercadilloRepository.toggleMeGustaProducto(
                comunidadId = producto.comunidadId,
                productoId = producto.id,
                usuarioUid = uid
            )
        }
    }
}