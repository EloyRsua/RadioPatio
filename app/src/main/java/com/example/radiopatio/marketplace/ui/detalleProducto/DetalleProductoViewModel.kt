package com.example.radiopatio.marketplace.ui.detalleProducto

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.radiopatio.marketplace.data.MercadilloRepository
import com.example.radiopatio.marketplace.model.EstadoProducto
import com.example.radiopatio.marketplace.model.Producto
import com.example.radiopatio.mensajeria.model.Conversacion
import com.example.radiopatio.usuarios.UserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch

/**
 * Estado de la UI para la pantalla de detalle de un producto del mercadillo.
 */
data class DetalleProductoUiState(
    val cargando: Boolean = true,
    val producto: Producto? = null,
    val esPropietario: Boolean = false,
    val esComprador: Boolean = false,
    val esAdmin: Boolean = false,
    val esFavorito: Boolean = false,
    val diasRestantes: Long = 0L,
    val pinInput: String = "",
    val errorPin: String? = null,
    val validandoPin: Boolean = false,
    val conversacionesProducto: List<Conversacion> = emptyList(),
    val mensaje: String? = null
)

/**
 * Factoría para inyectar dependencias en DetalleProductoViewModel.
 */
class DetalleProductoViewModelFactory(
    private val productoId: String,
    private val mercadilloRepository: MercadilloRepository,
    private val userRepository: UserRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return DetalleProductoViewModel(productoId, mercadilloRepository, userRepository) as T
    }
}

/**
 * ViewModel del detalle de un producto:
 * - Observa el producto reactivamente desde Room (Caché local como Single Source of Truth).
 * - Sincroniza bajo demanda con Firestore si el producto no estaba en Room (ej. al abrirlo desde notificación).
 * - Delega todas las acciones en MercadilloRepository.
 * - Si el usuario es el vendedor, escucha las conversaciones asociadas a este producto para el chat.
 */
class DetalleProductoViewModel(
    private val productoId: String,
    private val mercadilloRepository: MercadilloRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    var uiState by mutableStateOf(DetalleProductoUiState())
        private set

    val currentUid: String
        get() = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

    private var conversacionesListener: ListenerRegistration? = null

    init {
        observarUsuarioActual()
        observarProducto()
        cargarProductoSiFalta()
    }

    private fun observarUsuarioActual() {
        viewModelScope.launch {
            userRepository.observarUsuarioActual().collect { usuario ->
                uiState = uiState.copy(esAdmin = usuario?.esAdministradorFincas == true)
            }
        }
    }

    /**
     * Observa el producto en Room mediante Flow.
     */
    private fun observarProducto() {
        if (productoId.isBlank()) {
            uiState = uiState.copy(cargando = false)
            return
        }

        viewModelScope.launch {
            mercadilloRepository.observarProductoPorId(productoId).collect { producto ->
                if (producto == null) {
                    uiState = uiState.copy(cargando = false, producto = null)
                    return@collect
                }

                // Si venció el plazo de entrega sin confirmar el PIN, vuelve a DISPONIBLE
                mercadilloRepository.cancelarEntregaSiVencida(producto)

                val ahora = System.currentTimeMillis()
                val diffMilis = producto.fechaLimiteEntrega - ahora
                val diasRestantes = if (diffMilis > 0) (diffMilis / (24 * 60 * 60 * 1000L)) + 1 else 0L
                val esProp = (producto.vendedorUid == currentUid)

                uiState = uiState.copy(
                    cargando = false,
                    producto = producto,
                    esPropietario = esProp,
                    esComprador = (producto.compradorUid == currentUid),
                    esFavorito = producto.esFavoritoDe(currentUid),
                    diasRestantes = diasRestantes
                )

                // Si es propietario, escuchar las conversaciones de interesados
                observarConversacionesProducto(
                    comunidadId = producto.comunidadId,
                    productoId = producto.id,
                    esPropietario = esProp
                )
            }
        }
    }

    /**
     * Si el producto no estaba en Room (por venir directo de una notificación o ser previo),
     * lo busca en Firestore y lo mete en Room para que observarProducto() lo recoja.
     */
    private fun cargarProductoSiFalta() {
        if (productoId.isBlank()) return
        viewModelScope.launch {
            val usuario = userRepository.getCurrentUserData().getOrNull()
            val comId = usuario?.comunidadId.orEmpty()
            uiState = uiState.copy(esAdmin = usuario?.esAdministradorFincas == true)
            mercadilloRepository.refrescarProductoPorId(productoId, comId)
        }
    }

    /**
     * Escucha en Firestore las conversaciones que los vecinos han abierto sobre este artículo.
     */
    private fun observarConversacionesProducto(
        comunidadId: String,
        productoId: String,
        esPropietario: Boolean
    ) {
        conversacionesListener?.remove()
        conversacionesListener = null

        if (!esPropietario || currentUid.isBlank() || productoId.isBlank()) {
            uiState = uiState.copy(conversacionesProducto = emptyList())
            return
        }

        val comIdBusqueda = comunidadId.ifBlank { "general" }
        conversacionesListener = FirebaseFirestore.getInstance().collection("comunidades")
            .document(comIdBusqueda)
            .collection("conversaciones")
            .whereEqualTo("productoId", productoId)
            .addSnapshotListener { snap, _ ->
                val lista = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(Conversacion::class.java)?.copy(id = doc.id)
                }?.sortedByDescending { it.ultimoMensajeTimestamp }.orEmpty()

                uiState = uiState.copy(conversacionesProducto = lista)
            }
    }

    /**
     * El vecino actual solicita comprar o tomar prestado el producto.
     */
    fun onComprarOPrestar() {
        if (uiState.esAdmin) return             // bloquea la compra/prestamo si es admin
        val prod = uiState.producto ?: return
        viewModelScope.launch {
            val usuario = userRepository.getCurrentUserData().getOrNull()
            val nombreComprador = usuario?.nombre?.ifBlank { "Un vecino" } ?: "Un vecino"
            val pisoComprador = usuario?.vivienda?.takeIf { it != "Sin vivienda asignada" }.orEmpty()

            mercadilloRepository.comprarOPrestar(
                producto = prod,
                compradorUid = currentUid,
                compradorNombre = nombreComprador,
                compradorPiso = pisoComprador
            )
        }
    }

    fun onPinInputChange(nuevoValor: String) {
        val soloDigitos = nuevoValor.filter { it.isDigit() }.take(4)
        uiState = uiState.copy(
            pinInput = soloDigitos,
            errorPin = null
        )
    }

    /**
     * Se confirma la entrega con un PIN
     */
    fun onConfirmarEntregaConPin() {
        val prod = uiState.producto ?: return
        if (uiState.pinInput.length != 4) {
            uiState = uiState.copy(errorPin = "El código PIN debe tener 4 dígitos.")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(validandoPin = true, errorPin = null)
            mercadilloRepository.confirmarEntregaConPin(prod, uiState.pinInput)
                .onSuccess {
                    uiState = uiState.copy(
                        validandoPin = false,
                        pinInput = "",
                        errorPin = null
                    )
                }
                .onFailure { e ->
                    uiState = uiState.copy(
                        validandoPin = false,
                        errorPin = e.message ?: "El código PIN no es correcto."
                    )
                }
        }
    }

    /**
     * Añade o quita el producto de favoritos. El administrador no puede dar me gusta.
     */
    fun toggleFavorito() {
        if (uiState.esAdmin) return
        val prod = uiState.producto ?: return
        val uid = currentUid.ifBlank { return }
        val comId = prod.comunidadId.ifBlank { return }

        viewModelScope.launch {
            mercadilloRepository.toggleMeGustaProducto(
                comunidadId = comId,
                productoId = prod.id,
                usuarioUid = uid
            )
        }
    }

    fun onEliminarProducto(onEliminado: () -> Unit) {
        val prod = uiState.producto ?: return

        val puedeEliminar = uiState.esAdmin || (uiState.esPropietario && prod.estado == EstadoProducto.DISPONIBLE)

        if (!puedeEliminar || prod.comunidadId.isBlank() || prod.id.isBlank()) return

        viewModelScope.launch {
            mercadilloRepository.eliminarProducto(
                producto = prod,
                comunidadIdActual = prod.comunidadId,
                eliminadoPorAdmin = uiState.esAdmin && !uiState.esPropietario
            ).onSuccess {
                onEliminado()
            }.onFailure { e ->
                uiState = uiState.copy(
                    mensaje = e.localizedMessage ?: "Error al eliminar el anuncio."
                )
            }
        }
    }

    fun limpiarMensaje() {
        uiState = uiState.copy(mensaje = null)
    }

    override fun onCleared() {
        super.onCleared()
        conversacionesListener?.remove()
    }
}