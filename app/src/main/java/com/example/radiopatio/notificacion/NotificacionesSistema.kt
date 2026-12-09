package com.example.radiopatio.notificacion

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.radiopatio.MainActivity
import com.example.radiopatio.R
import com.example.radiopatio.notificacion.model.Notificacion

object NotificacionesSistema {

    const val CANAL_ID = "radiopatio_avisos"
    private const val CANAL_NOMBRE = "Avisos de RadioPatio"
    private const val PREFS_NAME = "notificaciones_mostradas_prefs"
    private const val KEY_IDS_MOSTRADOS = "ids_mostrados"

    // Crea el canal de notificaciones
    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ID,
                CANAL_NOMBRE,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notificaciones de compras, ventas, préstamos y avisos de la comunidad"
            }
            val gestor = context.getSystemService(NotificationManager::class.java)
            gestor?.createNotificationChannel(canal)
        }
    }

    // Comprueba si el permiso POST_NOTIFICATIONS está dado
    fun tienePermiso(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    // Muestra la notificación en el móvil si no está leída, hay permiso y no se mostró antes a este usuario
    fun mostrarNotificacionSiNueva(context: Context, notificacion: Notificacion) {
        if (notificacion.id.isBlank() || notificacion.leida) return
        if (!tienePermiso(context)) return
        if (yaFueMostrada(context, notificacion.destinatarioUid, notificacion.id)) return

        // Intent para abrir MainActivity al tocar la notificación
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("notificacionId", notificacion.id)
            putExtra("productoId", notificacion.productoId)
            putExtra("publicacionId", notificacion.publicacionId)
        }

        val abrirApp = PendingIntent.getActivity(
            context,
            notificacion.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Construye la notificación y hace que se cierre sola al pulsarla
        val builder = NotificationCompat.Builder(context, CANAL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(notificacion.titulo.ifBlank { "RadioPatio" })
            .setContentText(notificacion.mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notificacion.mensaje))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(context)
                .notify(notificacion.id.hashCode(), builder.build())
            marcarComoMostrada(context, notificacion.destinatarioUid, notificacion.id)
        } catch (_: SecurityException) {
            // Si el usuario quita el permiso a mitad, no revienta la app
        }
    }

    // Comprueba si esa notificación ya se mostró para ese usuario concreto
    private fun yaFueMostrada(context: Context, uid: String, id: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val clave = "${KEY_IDS_MOSTRADOS}_${uid.ifBlank { "anonimo" }}"
        val ids = prefs.getStringSet(clave, emptySet()) ?: emptySet()
        return ids.contains(id)
    }

    // Guarda el id de la notificación asociada a ese usuario
    private fun marcarComoMostrada(context: Context, uid: String, id: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val clave = "${KEY_IDS_MOSTRADOS}_${uid.ifBlank { "anonimo" }}"
        val actuales = prefs.getStringSet(clave, emptySet())?.toMutableSet() ?: mutableSetOf()
        actuales.add(id)
        prefs.edit().putStringSet(clave, actuales).apply()
    }

    // Borra el historial local de notificaciones mostradas (útil al cerrar sesión)
    fun limpiarMostradas(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}