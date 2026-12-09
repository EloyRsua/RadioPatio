package com.example.radiopatio.notificacion.data

import com.example.radiopatio.notificacion.model.Notificacion
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Repositorio para gestionar las notificaciones de los usuarios en Cloud Firestore.
 */
class NotificacionesRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun coleccionNotificaciones() = db.collection(COLECCION_NOTIFICACIONES)

    /**
     * Observa en tiempo real las notificaciones dirigidas a [usuarioUid], ordenadas de más reciente a más antigua.
     */
    fun observarNotificacionesUsuario(
        usuarioUid: String,
        onError: (String) -> Unit = {}
    ): Flow<List<Notificacion>> = callbackFlow {
        if (usuarioUid.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }

        val registration = coleccionNotificaciones()
            .whereEqualTo("destinatarioUid", usuarioUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error.localizedMessage ?: "Error al cargar las notificaciones.")
                    return@addSnapshotListener
                }

                val lista = snapshot?.documents?.mapNotNull { doc ->
                    Notificacion(
                        id = doc.id,
                        destinatarioUid = doc.getString("destinatarioUid") ?: "",
                        titulo = doc.getString("titulo") ?: "",
                        mensaje = doc.getString("mensaje") ?: "",
                        fecha = doc.getLong("fecha") ?: 0L,
                        leida = doc.getBoolean("leida") ?: false,
                        productoId = doc.getString("productoId") ?: "",
                        publicacionId = doc.getString("publicacionId") ?: ""
                    )
                }?.sortedByDescending { it.fecha } ?: emptyList()

                trySend(lista)
            }

        awaitClose {
            registration.remove()
        }
    }

    /**
     * Marca una notificación individual como leída.
     */
    suspend fun marcarComoLeida(notificacionId: String): Result<Unit> {
        if (notificacionId.isBlank()) return Result.success(Unit)
        return try {
            coleccionNotificaciones()
                .document(notificacionId)
                .update("leida", true)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Marca en un único lote todas las notificaciones indicadas como leídas.
     */
    suspend fun marcarTodasComoLeidas(notificacionesIds: List<String>): Result<Unit> {
        val idsValidos = notificacionesIds.filter { it.isNotBlank() }
        if (idsValidos.isEmpty()) return Result.success(Unit)

        return try {
            val batch = db.batch()
            idsValidos.forEach { id ->
                batch.update(coleccionNotificaciones().document(id), "leida", true)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val COLECCION_NOTIFICACIONES = "notificaciones"
    }
}
