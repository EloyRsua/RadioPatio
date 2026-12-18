package com.example.radiopatio.marketplace.data

import android.content.Context
import android.net.Uri
import com.example.radiopatio.comunidad.data.ComunidadRepository
import com.example.radiopatio.data.producto.ProductoDao
import com.example.radiopatio.data.producto.ProductoEntidad
import com.example.radiopatio.marketplace.model.CategoriaProducto
import com.example.radiopatio.marketplace.model.EstadoProducto
import com.example.radiopatio.marketplace.model.Producto
import com.example.radiopatio.media.CloudinaryHelper
import com.example.radiopatio.notificacion.model.NotificacionesHelper
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Repositorio de Cloud Firestore para el módulo de Mercadillo dentro de la subcolección
 * `comunidades/{comunidadId}/productos`, con sincronización en tiempo real
 * y aislamiento obligatorio por `comunidadId`.
 */
class MercadilloRepository(
    private val productoDao: ProductoDao,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun coleccionProductos(comunidadId: String): CollectionReference =
        db.collection(ComunidadRepository.COLECCION_COMUNIDADES)
            .document(comunidadId)
            .collection(COLECCION_PRODUCTOS)

    // 1. Observacion desde room

    fun observarProductos(): Flow<List<Producto>> {
        return productoDao.observarTodos().map { entidades ->
            entidades.map { entidadToProducto(it) }
        }
    }

    fun observarProductoPorId(id: String): Flow<Producto?> {
        return productoDao.observarPorId(id).map { entidad ->
            entidad?.let { entidadToProducto(it) }
        }
    }

    // 2. Actualizacion desde firestore hacia room
    suspend fun actualizarProductos(comunidadId: String) {
        if (comunidadId.isBlank()) {
            productoDao.eliminarTodos()
            return
        }

        val snapshot = coleccionProductos(comunidadId)
            .get().await()

        val entidades = snapshot.documents.mapNotNull { doc ->
            documentToEntidad(doc, comunidadId)
        }

        productoDao.sustituirTodos(entidades)
    }

    // 3. Operaciones de escritura

    private suspend fun subirFotosProducto(
        context: Context?,
        fotosUris: List<String>,
        comunidadId: String,
        productoId: String
    ): List<String> {
        if (fotosUris.isEmpty()) return emptyList()
        val ctx = context ?: return fotosUris.filter { it.startsWith("http://") || it.startsWith("https://") }

        return fotosUris.mapNotNull { rawUri ->
            if (rawUri.isBlank()) return@mapNotNull null
            if (rawUri.startsWith("http://") || rawUri.startsWith("https://")) {
                rawUri
            } else {
                CloudinaryHelper.subirUri(
                    context = ctx,
                    uri = Uri.parse(rawUri),
                    carpeta = "comunidades/$comunidadId/productos/$productoId"
                )
            }
        }
    }

    private fun eliminarFotosProducto(urlsFotos: List<String>) {
        // Sin Firebase Storage, la limpieza se realiza eliminando el documento en Firestore y Room.
    }

    /**
     * Publica un nuevo anuncio en `comunidades/{comunidadId}/productos`
     * asociándolo obligatoriamente a [comunidadId].
     */
    suspend fun crearProducto(
        producto: Producto,
        comunidadId: String,
        vendedorUid: String,
        vendedorNombre: String,
        context: Context? = null
    ): Result<Producto> {
        if (comunidadId.isBlank()) {
            return Result.failure(IllegalStateException("Debes pertenecer a una comunidad para publicar anuncios."))
        }
        if (producto.titulo.isBlank()) {
            return Result.failure(IllegalArgumentException("El título del artículo es obligatorio."))
        }

        return try {
            val docRef = coleccionProductos(comunidadId).document()
            val fechaCreacion = System.currentTimeMillis()
            val ubicacionLimpia = producto.ubicacion.trim().ifBlank { "Mi portal" }
            val urlsFotos = subirFotosProducto(
                context = context,
                fotosUris = producto.fotos,
                comunidadId = comunidadId,
                productoId = docRef.id
            )

            val creado = producto.copy(
                id = docRef.id,
                comunidadId = comunidadId,
                vendedorUid = vendedorUid,
                vendedorNombre = vendedorNombre,
                ubicacion = ubicacionLimpia,
                fechaCreacion = fechaCreacion,
                fotos = urlsFotos,
                estado = EstadoProducto.DISPONIBLE,
                likes = emptyList()
            )

            val payload = mapOf(
                "id" to creado.id,
                "comunidadId" to creado.comunidadId,
                "vendedorUid" to creado.vendedorUid,
                "vendedorNombre" to creado.vendedorNombre,
                "compradorUid" to "",
                "titulo" to creado.titulo,
                "descripcion" to creado.descripcion,
                "precio" to creado.precio,
                "ubicacion" to creado.ubicacion,
                "fechaCreacion" to creado.fechaCreacion,
                "categoria" to creado.categoriaProducto.name,
                "esParaComprar" to creado.esParaComprar,
                "marca" to creado.marca,
                "color" to creado.color,
                "estadoUso" to creado.estadoUso,
                "fotos" to creado.fotos,
                "estado" to creado.estado.name,
                "plazoDiasEntrega" to creado.plazoDiasEntrega,
                "diasPrestamo" to creado.diasPrestamo,
                "codigoEntrega" to "",
                "likes" to emptyList<String>(),
                "likesNotificados" to emptyList<String>()
            )

            docRef.set(payload).await()
            actualizarProductos(comunidadId)
            //Log.i(TAG, "Producto guardado en Firestore: ${docRef.path}")
            Result.success(creado)
        } catch (e: Exception) {
            //Log.e(TAG, "Error creando producto en Firestore", e)
            Result.failure(e)
        }
    }

    /**
     * Elimina un anuncio de Firestore verificando que pertenezca a la comunidad activa.
     */
    suspend fun eliminarProducto(
        producto: Producto,
        comunidadIdActual: String,
        eliminadoPorAdmin: Boolean = false
    ): Result<Unit> {
        if (comunidadIdActual.isBlank() || producto.comunidadId != comunidadIdActual) {
            return Result.failure(SecurityException("No puedes eliminar un anuncio de otra comunidad."))
        }
        if (producto.id.isBlank()) {
            return Result.failure(IllegalArgumentException("El anuncio no tiene identificador remoto."))
        }

        return try {
            eliminarFotosProducto(producto.fotos)
            coleccionProductos(comunidadIdActual)
                .document(producto.id)
                .delete()
                .await()

            if(eliminadoPorAdmin && producto.vendedorUid.isNotBlank()){
                NotificacionesHelper.enviarNotificacion(
                    destinatarioUid = producto.vendedorUid,
                    titulo = "Anuncio retirado por administración",
                    mensaje = "El administrador de tu comunidad ha eliminado tu anuncio \"${producto.titulo}\" por incumplir las normas."
                )

                // Si algún vecino lo tenía reservado en ese momento, también le avisamos
                if (producto.estado == EstadoProducto.EN_ENTREGA && producto.compradorUid.isNotBlank()) {
                    NotificacionesHelper.enviarNotificacion(
                        destinatarioUid = producto.compradorUid,
                        titulo = "Reserva cancelada por administración",
                        mensaje = "El anuncio \"${producto.titulo}\" que tenías reservado ha sido retirado por el administrador de la comunidad."
                    )
                }
            }

            actualizarProductos(comunidadIdActual)
            Result.success(Unit)
        } catch (e: Exception) {
            //Log.e("MercadilloRepository", "Error eliminando producto en Firestore", e)
            Result.failure(e)
        }
    }

    /**
     * Vacía la caché local de productos en Room (útil al salir o cambiar de comunidad).
     */
    suspend fun limpiarCacheLocal(){
        productoDao.eliminarTodos()
    }

    /**
     * Elimina todos los productos publicados por [usuarioUid] en [comunidadId]
     * y libera las reservas que tuviera en curso.
     */
    suspend fun eliminarProductosDeUsuarioEnComunidad(
        comunidadId: String,
        usuarioUid: String
    ): Result<Unit> {
        if (comunidadId.isBlank() || usuarioUid.isBlank()) {
            return Result.success(Unit)
        }

        return try {
            val colRef = coleccionProductos(comunidadId)
            val propios = (
                    colRef.whereEqualTo("vendedorUid", usuarioUid).get().await().documents +
                            colRef.whereEqualTo("autorUid", usuarioUid).get().await().documents
                    ).distinctBy { it.id }
                .filter { doc ->
                    val estado = doc.getString("estado").orEmpty()
                    estado != EstadoProducto.EN_ENTREGA.name && estado != EstadoProducto.PRESTADO.name
                }

            if (propios.isNotEmpty()) {
                val batch = db.batch()
                propios.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Añade o quita el producto de los favoritos del usuario en la BD
     */
    suspend fun toggleMeGustaProducto(
        comunidadId: String,
        productoId: String,
        usuarioUid: String
    ): Result<Boolean> {
        if (comunidadId.isBlank() || productoId.isBlank() || usuarioUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Faltan datos para reaccionar al producto."))
        }

        return try {
            val docRef = obtenerDocRefProducto(comunidadId, productoId)

            val snapshot = docRef.get().await()

            val vendedorUid = snapshot.getString("vendedorUid") ?: ""
            val titulo = snapshot.getString("titulo") ?: "tu artículo"

            if (vendedorUid == usuarioUid) {
                return Result.success(false)
            }

            @Suppress("UNCHECKED_CAST")
            val likes = snapshot.get("likes") as? List<String> ?: emptyList()

            @Suppress("UNCHECKED_CAST")
            val likesNotificados = snapshot.get("likesNotificados") as? List<String> ?: emptyList()

            val yaEsFavorito = likes.contains(usuarioUid)

            if (yaEsFavorito) {
                docRef.update("likes", FieldValue.arrayRemove(usuarioUid)).await()
            } else {
                val yaFueNotificado = likesNotificados.contains(usuarioUid)

                docRef.update(
                    mapOf(
                        "likes" to FieldValue.arrayUnion(usuarioUid),
                        "likesNotificados" to FieldValue.arrayUnion(usuarioUid)
                    )
                ).await()

                if (!yaFueNotificado && vendedorUid.isNotBlank()) {
                    NotificacionesHelper.enviarNotificacion(
                        destinatarioUid = vendedorUid,
                        titulo = "¡A alguien le gusta tu artículo!",
                        mensaje = "A un vecino le ha gustado tu artículo \"$titulo\".",
                        productoId = productoId
                    )
                }
            }
            actualizarProductos(comunidadId)
            Result.success(!yaEsFavorito)
        } catch (e: Exception) {
            //Log.e(TAG, "Error en toggleMeGustaProducto", e)
            Result.failure(e)
        }
    }

    suspend fun comprarOPrestar(
        producto: Producto,
        compradorUid: String,
        compradorNombre: String,
        compradorPiso: String
    ): Result<Unit> {
        if (producto.comunidadId.isBlank() || producto.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Producto sin comunidad o identificador."))
        }

        return try {
            val plazoDias = producto.plazoDiasEntrega
            val fechaActual = System.currentTimeMillis()
            val fechaLimite = fechaActual + (plazoDias * MILIS_POR_DIA)
            val pinEntrega = (1000..9999).random().toString()

            val updates = mapOf<String, Any>(
                "estado" to EstadoProducto.EN_ENTREGA.name,
                "compradorUid" to compradorUid,
                "compradorNombre" to compradorNombre,
                "compradorPiso" to compradorPiso,
                "fechaCompra" to fechaActual,
                "fechaLimiteEntrega" to fechaLimite,
                "codigoEntrega" to pinEntrega
            )

            coleccionProductos(producto.comunidadId)
                .document(producto.id)
                .update(updates)
                .await()

            val datosVecino = if (compradorPiso.isNotBlank()) "$compradorNombre ($compradorPiso)" else compradorNombre
            val titulo = if (producto.esParaComprar) "¡Artículo vendido!" else "¡Préstamo solicitado!"
            val mensaje = if (producto.esParaComprar) {
                "El vecino $datosVecino ha comprado \"${producto.titulo}\". Tienes $plazoDias días para llevárselo."
            } else {
                "El vecino $datosVecino ha solicitado el préstamo de \"${producto.titulo}\"."
            }

            NotificacionesHelper.enviarNotificacion(
                destinatarioUid = producto.vendedorUid,
                titulo = titulo,
                mensaje = mensaje,
                productoId = producto.id
            )

            actualizarProductos(producto.comunidadId)
            Result.success(Unit)
        } catch (e: Exception) {
            //Log.e(TAG, "Error en comprarOPrestar", e)
            Result.failure(e)
        }
    }

    suspend fun confirmarEntregaConPin(
        producto: Producto,
        pinIntroducido: String
    ): Result<Unit> {
        if (producto.estado != EstadoProducto.EN_ENTREGA) {
            return Result.failure(IllegalStateException("Este artículo no está pendiente de entrega."))
        }

        val pinLimpio = pinIntroducido.trim()
        if (producto.codigoEntrega.isBlank() || pinLimpio != producto.codigoEntrega) {
            return Result.failure(IllegalArgumentException("El código PIN introducido no es correcto."))
        }

        return try {
            val estadoFinal = if (producto.esParaComprar) {
                EstadoProducto.VENDIDO.name
            } else {
                EstadoProducto.PRESTADO.name
            }

            val updates = hashMapOf<String, Any>(
                "estado" to estadoFinal,
                "codigoEntrega" to ""
            )

            if (!producto.esParaComprar) {
                val fechaLimiteDevolucion = System.currentTimeMillis() + (producto.diasPrestamo * MILIS_POR_DIA)
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                updates["fechaDevolucion"] = sdf.format(Date(fechaLimiteDevolucion))
            }

            obtenerDocRefProducto(producto.comunidadId, producto.id)
                .update(updates)
                .await()

            NotificacionesHelper.enviarNotificacion(
                destinatarioUid = producto.vendedorUid,
                titulo = "Entrega confirmada con PIN",
                mensaje = "El comprador ha verificado el PIN y recibido \"${producto.titulo}\". ¡Trato completado!",
                productoId = producto.id
            )

            actualizarProductos(producto.comunidadId)
            Result.success(Unit)
        } catch (e: Exception) {
            //Log.e(TAG, "Error en confirmarEntregaConPin", e)
            Result.failure(e)
        }
    }

    suspend fun cancelarEntregaSiVencida(producto: Producto) {
        val ahora = System.currentTimeMillis()
        if (producto.estado == EstadoProducto.EN_ENTREGA &&
            producto.fechaLimiteEntrega > 0 &&
            ahora > producto.fechaLimiteEntrega
        ) {
            try {
                val updates = mapOf<String, Any>(
                    "estado" to EstadoProducto.DISPONIBLE.name,
                    "compradorUid" to "",
                    "compradorNombre" to "",
                    "compradorPiso" to "",
                    "fechaCompra" to 0L,
                    "fechaLimiteEntrega" to 0L,
                    "codigoEntrega" to ""
                )

                obtenerDocRefProducto(producto.comunidadId, producto.id)
                    .update(updates)
                    .await()

                if (producto.vendedorUid.isNotBlank()) {
                    NotificacionesHelper.enviarNotificacion(
                        destinatarioUid = producto.vendedorUid,
                        titulo = "Plazo de entrega vencido",
                        mensaje = "Han pasado los días sin confirmar la entrega de \"${producto.titulo}\". El anuncio vuelve a estar disponible.",
                        productoId = producto.id
                    )
                }

                if (producto.compradorUid.isNotBlank()) {
                    NotificacionesHelper.enviarNotificacion(
                        destinatarioUid = producto.compradorUid,
                        titulo = "Reserva cancelada por plazo",
                        mensaje = "No se confirmó la entrega de \"${producto.titulo}\" dentro del plazo. El artículo vuelve al mercadillo.",
                        productoId = producto.id
                    )
                }

                actualizarProductos(producto.comunidadId)
            } catch (e: Exception) {
                //Log.e(TAG, "Error cancelando entrega vencida", e)
            }
        }
    }

    /**
     * Busca un producto por ID en Firestore (primero en subcolección de comunidad,
     * luego en colección raíz como fallback para productos existentes) y lo guarda en Room.
     */
    suspend fun refrescarProductoPorId(productoId: String, comunidadId: String? = null) {
        if (productoId.isBlank()) return

        try {
            var docSnapshot: DocumentSnapshot? = null
            var comIdEfectiva = comunidadId.orEmpty()

            if (comIdEfectiva.isNotBlank()) {
                val subDoc = coleccionProductos(comIdEfectiva)
                    .document(productoId)
                    .get()
                    .await()
                if (subDoc.exists()) {
                    docSnapshot = subDoc
                }
            }

            if (docSnapshot == null) {
                val rootDoc = db.collection(COLECCION_PRODUCTOS)
                    .document(productoId)
                    .get()
                    .await()
                if (rootDoc.exists()) {
                    docSnapshot = rootDoc
                    if (comIdEfectiva.isBlank()) {
                        comIdEfectiva = rootDoc.getString("comunidadId").orEmpty()
                    }
                }
            }

            if (docSnapshot != null && docSnapshot.exists()) {
                val entidad = documentToEntidad(docSnapshot, comIdEfectiva)
                if (entidad != null) {
                    productoDao.insertarTodos(listOf(entidad))
                    //Log.i(TAG, "Producto $productoId sincronizado a Room con éxito.")
                }
            }
        } catch (e: Exception) {
            //Log.e(TAG, "Error refrescando producto $productoId desde Firestore", e)
        }
    }

    private suspend fun obtenerDocRefProducto(comunidadId: String, productoId: String): DocumentReference {
        if (comunidadId.isNotBlank()) {
            val candidate = coleccionProductos(comunidadId).document(productoId)
            val snap = try { candidate.get().await() } catch (e: Exception) { null }
            if (snap != null && snap.exists()) return candidate
        }
        return db.collection(COLECCION_PRODUCTOS).document(productoId)
    }

    // 4. Mappers
    private fun documentToEntidad(doc: DocumentSnapshot, comunidadId: String): ProductoEntidad? {
        val titulo = doc.getString("titulo") ?: return null
        val plazoDias = doc.getLong("plazoDiasEntrega")?.toInt() ?: 7
        val fechaCompra = doc.getLong("fechaCompra") ?: 0L
        val fechaLimite = doc.getLong("fechaLimiteEntrega")
            ?: if (fechaCompra > 0L) fechaCompra + (plazoDias * MILIS_POR_DIA) else 0L

        @Suppress("UNCHECKED_CAST")
        val fotos = doc.get("fotos") as? List<String> ?: emptyList()

        @Suppress("UNCHECKED_CAST")
        val likes = doc.get("likes") as? List<String> ?: emptyList()

        return ProductoEntidad(
            id = doc.id,
            comunidadId = doc.getString("comunidadId") ?: comunidadId,
            vendedorUid = doc.getString("vendedorUid") ?: doc.getString("autorUid") ?: "",
            vendedorNombre = doc.getString("vendedorNombre") ?: "",
            compradorUid = doc.getString("compradorUid") ?: "",
            titulo = titulo,
            descripcion = doc.getString("descripcion") ?: "",
            precio = doc.getString("precio") ?: "",
            ubicacion = doc.getString("ubicacion") ?: "Comunidad",
            fechaCreacion = doc.getLong("fechaCreacion") ?: 0L,
            categoria = doc.getString("categoria") ?: CategoriaProducto.MUEBLES.name,
            esParaComprar = doc.getBoolean("esParaComprar") ?: true,
            marca = doc.getString("marca") ?: "",
            color = doc.getString("color") ?: "",
            estadoUso = doc.getString("estadoUso") ?: "",
            fotosSerializadas = fotos.joinToString(SEPARADOR_LISTA),
            estado = doc.getString("estado") ?: EstadoProducto.DISPONIBLE.name,
            compradorNombre = doc.getString("compradorNombre") ?: "",
            compradorPiso = doc.getString("compradorPiso") ?: "",
            fechaCompra = fechaCompra,
            plazoDiasEntrega = plazoDias,
            diasPrestamo = doc.getLong("diasPrestamo")?.toInt() ?: 7,
            fechaLimiteEntrega = fechaLimite,
            codigoEntrega = doc.getString("codigoEntrega") ?: "",
            fechaDevolucion = doc.getString("fechaDevolucion") ?: "",
            likesSerializados = likes.joinToString(SEPARADOR_LISTA)
        )
    }

    private fun entidadToProducto(entidad: ProductoEntidad): Producto {
        val categoria = CategoriaProducto.entries.find {
            it.name.equals(entidad.categoria, ignoreCase = true) ||
                    it.nombre.equals(entidad.categoria, ignoreCase = true)
        } ?: CategoriaProducto.MUEBLES

        val estado = try {
            EstadoProducto.valueOf(entidad.estado)
        } catch (e: Exception) {
            EstadoProducto.DISPONIBLE
        }

        val fotos = entidad.fotosSerializadas
            .split(SEPARADOR_LISTA)
            .filter { it.isNotBlank() }

        val likes = entidad.likesSerializados
            .split(SEPARADOR_LISTA)
            .filter { it.isNotBlank() }

        return Producto(
            id = entidad.id,
            comunidadId = entidad.comunidadId,
            vendedorUid = entidad.vendedorUid,
            vendedorNombre = entidad.vendedorNombre,
            compradorUid = entidad.compradorUid,
            titulo = entidad.titulo,
            descripcion = entidad.descripcion,
            precio = entidad.precio,
            ubicacion = entidad.ubicacion,
            fechaCreacion = entidad.fechaCreacion,
            categoriaProducto = categoria,
            esParaComprar = entidad.esParaComprar,
            marca = entidad.marca,
            color = entidad.color,
            estadoUso = entidad.estadoUso,
            fotos = fotos,
            estado = estado,
            compradorNombre = entidad.compradorNombre,
            compradorPiso = entidad.compradorPiso,
            fechaCompra = entidad.fechaCompra,
            plazoDiasEntrega = entidad.plazoDiasEntrega,
            diasPrestamo = entidad.diasPrestamo,
            fechaLimiteEntrega = entidad.fechaLimiteEntrega,
            codigoEntrega = entidad.codigoEntrega,
            fechaDevolucion = entidad.fechaDevolucion,
            likes = likes
        )
    }

    companion object {
        //private const val TAG = "MercadilloRepository"
        const val COLECCION_PRODUCTOS = "productos"
        private const val SEPARADOR_LISTA = "\n"
        private const val MILIS_POR_DIA = 24 * 60 * 60 * 1000L
    }
}