package com.example.radiopatio.publicacion.data

import com.example.radiopatio.comunidad.data.ComunidadRepository
import com.example.radiopatio.data.PublicacionEntidad
import com.example.radiopatio.notificacion.model.NotificacionesHelper
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Repositorio para gestionar las publicaciones del tablón en tiempo real con Cloud Firestore
 * dentro de la subcolección `comunidades/{comunidadId}/publicaciones`,
 * aplicando aislamiento obligatorio por `comunidadId`.
 */
class PublicacionRepository {

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    private fun coleccionPublicaciones(comunidadId: String): CollectionReference =
        db.collection(ComunidadRepository.COLECCION_COMUNIDADES)
            .document(comunidadId)
            .collection(COLECCION_PUBLICACIONES)

    /**
     * Mapea un [com.google.firebase.firestore.DocumentSnapshot] de Firestore a [com.example.radiopatio.data.PublicacionEntidad].
     */
    fun documentToPublicacion(doc: DocumentSnapshot): PublicacionEntidad? {
        val comunidadId = doc.getString("comunidadId") ?: return null
        if (comunidadId.isBlank()) return null

        val autor = doc.getString("autor") ?: "Vecino"
        val inicial = doc.getString("inicial")?.takeIf { it.isNotBlank() }
            ?: autor.trim().firstOrNull()?.uppercase()
            ?: "V"

        @Suppress("UNCHECKED_CAST")
        val listaLikes = doc.get("likes") as? List<String> ?: emptyList()

        return PublicacionEntidad(
            firestoreId = doc.id,
            comunidadId = comunidadId,
            autorUid = doc.getString("autorUid") ?: "",
            autor = autor,
            inicial = inicial,
            tiempoYUbica = doc.getString("tiempoYUbica") ?: "Comunidad",
            contenido = doc.getString("contenido") ?: "",
            meGusta = (doc.getLong("meGusta") ?: 0L).toInt(),
            likesUids = listaLikes.joinToString(","),       // empaquetamos los uids de los usuarios que dieron like
            comentarios = (doc.getLong("comentarios") ?: 0L).toInt(),
            timestamp = doc.getLong("timestamp") ?: 0L
        )
    }

    /**
     * Escucha en tiempo real únicamente las publicaciones pertenecientes a [comunidadId].
     */
    fun observarPublicacionesDeComunidad(
        comunidadId: String,
        onError: (String) -> Unit = {}
    ): Flow<List<PublicacionEntidad>> = callbackFlow {
        if (comunidadId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }

        var listener: ListenerRegistration? = null
        var emitioAlMenosUnaVez = false
        val subcoleccionRef = coleccionPublicaciones(comunidadId)
        //Log.i("PublicacionRepository", "Suscribiendo listener a ${subcoleccionRef.path}")

        try {
            listener = subcoleccionRef
                .whereEqualTo("comunidadId", comunidadId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
//                        Log.e(
//                            "PublicacionRepository",
//                            "Error escuchando publicaciones en ${subcoleccionRef.path}",
//                            error
//                        )
                        onError("Error de Firestore al cargar publicaciones: ${error.localizedMessage ?: error.code}")
                        if (!emitioAlMenosUnaVez) {
                            emitioAlMenosUnaVez = true
                            trySend(emptyList())
                        }
                        return@addSnapshotListener
                    }

                    val publicaciones = snapshot?.documents
                        ?.mapNotNull { documentToPublicacion(it) }
                        ?.filter { it.comunidadId == comunidadId }
                        ?.sortedByDescending { it.timestamp }
                        ?: emptyList()

//                    Log.i(
//                        "PublicacionRepository",
//                        "Snapshot ${subcoleccionRef.path}: ${publicaciones.size} docs (fromCache=${snapshot?.metadata?.isFromCache}, pending=${snapshot?.metadata?.hasPendingWrites()})"
//                    )
                    emitioAlMenosUnaVez = true
                    trySend(publicaciones)
                }
        } catch (e: Exception) {
//            Log.e(
//                "PublicacionRepository",
//                "Excepción escuchando publicaciones en ${subcoleccionRef.path}",
//                e
//            )
            onError("Error al conectar con Firestore: ${e.localizedMessage ?: "Error desconocido"}")
            if (!emitioAlMenosUnaVez) {
                emitioAlMenosUnaVez = true
                trySend(emptyList())
            }
        }

        awaitClose {
            listener?.remove()
        }
    }

    /**
     * Crea una nueva publicación en la subcolección `comunidades/{comunidadId}/publicaciones`
     * asociada obligatoriamente a [comunidadId].
     */
    suspend fun crearPublicacion(
        comunidadId: String,
        autorUid: String,
        autor: String,
        inicial: String,
        tiempoYUbica: String,
        contenido: String
    ): Result<PublicacionEntidad> {
        if (comunidadId.isBlank()) {
            return Result.failure(IllegalStateException("Debes pertenecer a una comunidad para publicar."))
        }
        if (contenido.isBlank()) {
            return Result.failure(IllegalArgumentException("El contenido de la publicación no puede estar vacío."))
        }

        return try {
            val docRef = coleccionPublicaciones(comunidadId).document()
            val timestamp = System.currentTimeMillis()
            val entidad = PublicacionEntidad(
                firestoreId = docRef.id,
                comunidadId = comunidadId,
                autorUid = autorUid,
                autor = autor,
                inicial = inicial,
                tiempoYUbica = tiempoYUbica,
                contenido = contenido,
                meGusta = 0,
                comentarios = 0,
                timestamp = timestamp
            )

            val payload = mapOf(
                "firestoreId" to entidad.firestoreId,
                "comunidadId" to entidad.comunidadId,
                "autorUid" to entidad.autorUid,
                "autor" to entidad.autor,
                "inicial" to entidad.inicial,
                "tiempoYUbica" to entidad.tiempoYUbica,
                "contenido" to entidad.contenido,
                "meGusta" to entidad.meGusta,
                "likes" to emptyList<String>(),
                "likesNotificados" to emptyList<String>(),
                "comentarios" to entidad.comentarios,
                "timestamp" to entidad.timestamp
            )

            docRef.set(payload).await()
            //Log.i("PublicacionRepository", "Publicación guardada en Firestore: ${docRef.path}")
            Result.success(entidad)
        } catch (e: Exception) {
            //Log.e("PublicacionRepository", "Error creando publicación en Firestore", e)
            Result.failure(e)
        }
    }

    /**
     * Elimina una publicación de Firestore verificando que pertenezca a la comunidad activa.
     */
    suspend fun eliminarPublicacion(
        publicacion: PublicacionEntidad,
        comunidadIdActual: String
    ): Result<Unit> {
        if (comunidadIdActual.isBlank() || publicacion.comunidadId != comunidadIdActual) {
            return Result.failure(SecurityException("No puedes eliminar una publicación de otra comunidad."))
        }

        return try {
            if (publicacion.firestoreId.isNotBlank()) {
                coleccionPublicaciones(comunidadIdActual)
                    .document(publicacion.firestoreId)
                    .delete()
                    .await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            //Log.e("PublicacionRepository", "Error eliminando publicación en Firestore", e)
            Result.failure(e)
        }
    }

    /**
     * Elimina todas las publicaciones creadas por [usuarioUid] en [comunidadId].
     */
    suspend fun eliminarPublicacionesDeUsuarioEnComunidad(
        comunidadId: String,
        usuarioUid: String
    ): Result<Unit> {
        if (comunidadId.isBlank() || usuarioUid.isBlank()) {
            return Result.success(Unit)
        }

        return try {
            val docs = coleccionPublicaciones(comunidadId)
                .whereEqualTo("autorUid", usuarioUid)
                .get()
                .await()
                .documents

            if (docs.isNotEmpty()) {
                val batch = db.batch()
                docs.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Da o quita el me gusta del usuario en la publicación
     */
    suspend fun toggleMeGusta(
        comunidadId: String,
        publicacionFirestoreId: String,
        usuarioUid: String
    ): Result<Boolean> {
        if (comunidadId.isBlank() || publicacionFirestoreId.isBlank() || usuarioUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Faltan datos para reaccionar a la publicación."))
        }

        return try {
            val docRef = coleccionPublicaciones(comunidadId)
                .document(publicacionFirestoreId)

            val snapshot = docRef.get().await()
            val autorUid = snapshot.getString("autorUid") ?: ""
            val contenido = snapshot.getString("contenido").orEmpty().take(30)
            val resumen = if (contenido.length == 30) "$contenido..." else contenido

            // Si es el propio autor, no permitir darse auto-like
            if (autorUid == usuarioUid) {
                return Result.success(false)
            }


            @Suppress("UNCHECKED_CAST")
            val likes = snapshot.get("likes") as? List<String> ?: emptyList()

            @Suppress("UNCHECKED_CAST")
            val likesNotificados = snapshot.get("likesNotificados") as? List<String> ?: emptyList()

            val yaLeGusta = likes.contains(usuarioUid)

            if (yaLeGusta) {
                // Quitar like (elimina el uid del array y resta 1 al contador)
                docRef.update(
                    mapOf(
                        "likes" to FieldValue.arrayRemove(usuarioUid),
                        "meGusta" to FieldValue.increment(-1)
                    )
                ).await()
                Result.success(false)
            } else {
                val yaFueNotificado = likesNotificados.contains(usuarioUid)

                // Dar like (añade el uid al array y suma 1 al contador)
                docRef.update(
                    mapOf(
                        "likes" to FieldValue.arrayUnion(usuarioUid),
                        "likesNotificados" to FieldValue.arrayUnion(usuarioUid),
                        "meGusta" to FieldValue.increment(1)
                    )
                ).await()

                if (!yaFueNotificado && autorUid.isNotBlank()) {
                    NotificacionesHelper.enviarNotificacion(
                        destinatarioUid = autorUid,
                        titulo = "Nuevo me gusta en tu publicación",
                        mensaje =
                        if (resumen.isNotBlank()) {
                            "A un vecino le ha gustado tu aviso: \"$resumen\"."
                        } else {
                            "A un vecino le ha gustado tu publicación en el tablón."
                        },
                        publicacionId = publicacionFirestoreId
                    )
                }

                Result.success(true)
            }
        } catch (e: Exception) {
            //Log.e("PublicacionRepository", "Error en toggleMeGusta", e)
            Result.failure(e)
        }
    }

    companion object {
        const val COLECCION_PUBLICACIONES = "publicaciones"
    }
}