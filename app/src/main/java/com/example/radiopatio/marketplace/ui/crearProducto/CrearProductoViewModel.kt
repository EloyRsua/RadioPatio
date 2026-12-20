package com.example.radiopatio.marketplace.ui.crearProducto

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.radiopatio.marketplace.data.MercadilloRepository
import com.example.radiopatio.marketplace.model.CategoriaProducto
import com.example.radiopatio.marketplace.model.EstadoProducto
import com.example.radiopatio.marketplace.model.Producto
import com.example.radiopatio.usuarios.UserRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Estado de la UI para la pantalla de crear de un producto del mercadillo.
 */
data class CrearProductoUiState(
    val titulo: String = "",
    val descripcion: String = "",
    val precio: String = "",
    val diasPrestamo: String = "",
    val esParaComprar: Boolean = true,
    val categoriaSeleccionada: CategoriaProducto = CategoriaProducto.TODOS,
    val marca: String = "",
    val colorArticulo: String = "",
    val estadoUsoSeleccionado: String = "Buen estado",
    val fotosUris: List<Uri> = emptyList(),
    val intentoPublicar: Boolean = false,
    val publicando: Boolean = false,
    val errorMensaje: String? = null
) {
    val errorTitulo: Boolean
        get() = intentoPublicar && titulo.isBlank()

    val errorPrecio: Boolean
        get() = intentoPublicar && esParaComprar && precio.isBlank()
}

/**
 * Factoría para inyectar dependencias en CrearProductoViewModel.
 */
class CrearProductoViewModelFactory(
    private val mercadilloRepository: MercadilloRepository,
    private val userRepository: UserRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CrearProductoViewModel::class.java)) {
            return CrearProductoViewModel(mercadilloRepository, userRepository) as T
        }
        throw IllegalArgumentException("Clase ViewModel desconocida: ${modelClass.name}")
    }
}

/**
 * ViewModel de Crear de un producto
 */
class CrearProductoViewModel(
    private val mercadilloRepository: MercadilloRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    companion object {
        const val MAX_FOTOS = 10
    }

    var uiState by mutableStateOf(CrearProductoUiState())
        private set

    fun onTituloChange(nuevo: String) {
        uiState = uiState.copy(titulo = nuevo)
    }

    fun onDescripcionChange(nuevo: String) {
        uiState = uiState.copy(descripcion = nuevo)
    }

    fun onPrecioChange(nuevo: String) {
        uiState = uiState.copy(precio = nuevo)
    }

    fun onDiasPrestamoChange(nuevo: String) {
        uiState = uiState.copy(diasPrestamo = nuevo.filter { it.isDigit() })
    }

    fun onModoChange(esComprar: Boolean) {
        uiState = uiState.copy(esParaComprar = esComprar)
    }

    fun onCategoriaChange(categoria: CategoriaProducto) {
        uiState = uiState.copy(categoriaSeleccionada = categoria)
    }

    fun onMarcaChange(nuevo: String) {
        uiState = uiState.copy(marca = nuevo)
    }

    fun onColorChange(nuevo: String) {
        uiState = uiState.copy(colorArticulo = nuevo)
    }

    fun onEstadoUsoChange(nuevo: String) {
        uiState = uiState.copy(estadoUsoSeleccionado = nuevo)
    }

    fun agregarFoto(uri: Uri) {
        agregarFotos(listOf(uri))
    }

    // Añade varias fotos respetando el límite de 10 y evitando duplicados exactos
    fun agregarFotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val actuales = uiState.fotosUris
        val huecos = (MAX_FOTOS - actuales.size).coerceAtLeast(0)
        if (huecos == 0) {
            uiState = uiState.copy(errorMensaje = "Solo puedes añadir hasta $MAX_FOTOS fotos por anuncio.")
            return
        }

        val candidatas = uris
            .distinct()
            .filterNot { nueva -> actuales.any { it.toString() == nueva.toString() } }

        val aceptadas = candidatas.take(huecos)
        val recortadas = candidatas.size > aceptadas.size

        if (aceptadas.isNotEmpty()) {
            uiState = uiState.copy(
                fotosUris = actuales + aceptadas,
                errorMensaje = if (recortadas) {
                    "Se han añadido ${aceptadas.size} fotos (máximo $MAX_FOTOS por anuncio)."
                } else {
                    null
                }
            )
        } else if (recortadas) {
            uiState = uiState.copy(errorMensaje = "Solo puedes añadir hasta $MAX_FOTOS fotos por anuncio.")
        }
    }

    fun eliminarFoto(uri: Uri) {
        uiState = uiState.copy(fotosUris = uiState.fotosUris - uri)
    }

    fun limpiarError() {
        uiState = uiState.copy(errorMensaje = null)
    }

    fun publicarProducto(context: Context, onSuccess: () -> Unit) {
        uiState = uiState.copy(intentoPublicar = true)

        if (uiState.titulo.isBlank() || (uiState.esParaComprar && uiState.precio.isBlank()) || uiState.publicando) {
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(publicando = true, errorMensaje = null)

            val usuario = userRepository.getCurrentUserData().getOrNull()
            val comId = usuario?.comunidadId.orEmpty()
            val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

            if (comId.isBlank() || uid.isBlank()) {
                uiState = uiState.copy(
                    publicando = false,
                    errorMensaje = "Debes pertenecer a una comunidad para publicar anuncios."
                )
                return@launch
            }

            val diasInt = uiState.diasPrestamo.toIntOrNull()?.coerceAtLeast(1) ?: 7
            val precioLimpio = uiState.precio.trim()
            val precioFinal = if (uiState.esParaComprar) {
                if (precioLimpio.contains("€")) precioLimpio else "$precioLimpio€"
            } else {
                "Préstamo ($diasInt días)"
            }

            val ubicacionReal = usuario?.vivienda
                ?.takeIf { it.isNotBlank() && it != "Sin vivienda asignada" }
                ?: "Mi portal"

            val categoriaFinal = if (uiState.categoriaSeleccionada == CategoriaProducto.TODOS) {
                CategoriaProducto.MUEBLES
            } else {
                uiState.categoriaSeleccionada
            }

            val nuevoProducto = Producto(
                titulo = uiState.titulo.trim(),
                descripcion = uiState.descripcion.trim(),
                precio = precioFinal,
                ubicacion = ubicacionReal,
                categoriaProducto = categoriaFinal,
                esParaComprar = uiState.esParaComprar,
                comunidadId = comId,
                vendedorUid = uid,
                vendedorNombre = usuario?.nombre.orEmpty(),
                marca = uiState.marca.trim(),
                color = uiState.colorArticulo.trim(),
                estadoUso = uiState.estadoUsoSeleccionado,
                fotos = uiState.fotosUris.map { it.toString() },
                estado = EstadoProducto.DISPONIBLE,
                plazoDiasEntrega = 7,
                diasPrestamo = diasInt
            )

            // MercadilloRepository.crearProducto se encarga de subir cada Uri de fotos a Cloudinary
            mercadilloRepository.crearProducto(
                producto = nuevoProducto,
                comunidadId = comId,
                vendedorUid = uid,
                vendedorNombre = usuario?.nombre.orEmpty(),
                context = context.applicationContext
            ).onSuccess {
                uiState = uiState.copy(publicando = false)
                onSuccess()
            }.onFailure { e ->
                uiState = uiState.copy(
                    publicando = false,
                    errorMensaje = e.localizedMessage ?: "Error al publicar el artículo"
                )
            }
        }
    }
}