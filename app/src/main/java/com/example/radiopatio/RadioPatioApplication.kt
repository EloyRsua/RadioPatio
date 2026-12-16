package com.example.radiopatio

import android.app.Application
import androidx.room.Room
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.radiopatio.comunidad.data.ComunidadRepository
import com.example.radiopatio.data.RadioPatioDatabase
import com.example.radiopatio.eventos.data.CalendarioRepository
import com.example.radiopatio.marketplace.data.MercadilloRepository
import com.example.radiopatio.notificacion.NotificacionesSistema
import com.example.radiopatio.notificacion.data.NotificacionesRepository
import com.example.radiopatio.notificacion.worker.ComprobarNotificacionesWorker
import com.example.radiopatio.publicacion.data.PublicacionRepository
import com.example.radiopatio.usuarios.UserRepository
import java.util.concurrent.TimeUnit

class RadioPatioApplication : Application() {

    val database: RadioPatioDatabase by lazy {
        Room.databaseBuilder(
            this,
            RadioPatioDatabase::class.java,
            "radiopatio.db"
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    val mercadilloRepository: MercadilloRepository by lazy {
        MercadilloRepository(database.productoDao())
    }

    val userRepository: UserRepository by lazy {
        UserRepository()
    }

    val comunidadRepository: ComunidadRepository by lazy {
        ComunidadRepository()
    }

    val calendarioRepository: CalendarioRepository by lazy {
        CalendarioRepository()
    }

    val notificacionesRepository: NotificacionesRepository by lazy {
        NotificacionesRepository()
    }

    val publicacionRepository: PublicacionRepository by lazy {
        PublicacionRepository()
    }

    override fun onCreate() {
        // Siempre lo primero en onCreate()
        super.onCreate()

        // Crea el canal de notificaciones del sistema
        NotificacionesSistema.crearCanal(this)

        // Exige tener conexión a internet para consultar Firestore en segundo plano
        val restricciones = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        // Programa la comprobación periódica cada 15 minutos
        val solicitudNotificaciones = PeriodicWorkRequestBuilder<ComprobarNotificacionesWorker>(
            15,
            TimeUnit.MINUTES
        )
            .setConstraints(restricciones)
            .build()

        // Conserva el trabajo si ya estaba programado
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "comprobar_notificaciones_radiopatio",
            ExistingPeriodicWorkPolicy.KEEP,
            solicitudNotificaciones
        )
    }
}