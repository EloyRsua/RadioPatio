package com.example.radiopatio.notificacion.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.radiopatio.notificacion.NotificacionesSistema
import com.example.radiopatio.notificacion.data.NotificacionesRepository
import com.example.radiopatio.notificacion.model.Notificacion
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class ComprobarNotificacionesWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    // Tarea que ejecuta WorkManager en segundo plano
    override suspend fun doWork(): Result {
        // Si no hay usuario logueado, terminamos sin hacer nada
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()

        return try {
            // Buscamos en Firestore las notificaciones no leídas de este usuario
            val snapshot = FirebaseFirestore.getInstance()
                .collection(NotificacionesRepository.COLECCION_NOTIFICACIONES)
                .whereEqualTo("destinatarioUid", uid)
                .whereEqualTo("leida", false)
                .get()
                .await()

            // Recorremos cada documento y lanzamos la notificación en el móvil si es nueva
            for (doc in snapshot.documents) {
                val notif = Notificacion(
                    id = doc.id,
                    destinatarioUid = doc.getString("destinatarioUid") ?: "",
                    titulo = doc.getString("titulo") ?: "",
                    mensaje = doc.getString("mensaje") ?: "",
                    fecha = doc.getLong("fecha") ?: 0L,
                    leida = doc.getBoolean("leida") ?: false,
                    productoId = doc.getString("productoId") ?: "",
                    publicacionId = doc.getString("publicacionId") ?: ""
                )
                NotificacionesSistema.mostrarNotificacionSiNueva(applicationContext, notif)
            }

            Result.success()
        } catch (e: Exception) {
            // Si falla la red, reintenta hasta 3 veces antes de marcar fallo
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}