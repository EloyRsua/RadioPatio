package com.example.radiopatio

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.radiopatio.navigation.AppNavHost
import com.example.radiopatio.navigation.BuscarComunidad
import com.example.radiopatio.navigation.Eventos
import com.example.radiopatio.navigation.Inicio
import com.example.radiopatio.navigation.InicioSesion
import com.example.radiopatio.navigation.Mercadillo
import com.example.radiopatio.navigation.Perfil
import com.example.radiopatio.navigation.Publicar
import com.example.radiopatio.navigation.RegistroNuevo
import com.example.radiopatio.navigation.Vecinos
import com.example.radiopatio.notificacion.NotificacionesSistema
import com.example.radiopatio.ui.theme.RadioPatioTheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {

    private val solicitarPermisoNotificaciones = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        Log.d("Permisos", "POST_NOTIFICATIONS concedido: $concedido")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                solicitarPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {

            val context = LocalContext.current
            val app = context.applicationContext as RadioPatioApplication
            val uidActual = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

            // Dispara la notificación del sistema si llega alguna no leída mientras la app está abierta
            LaunchedEffect(uidActual) {
                if (uidActual.isNotBlank()) {
                    app.notificacionesRepository
                        .observarNotificacionesUsuario(uidActual)
                        .collect { lista ->
                            lista.filter { !it.leida }.forEach { notif ->
                                NotificacionesSistema.mostrarNotificacionSiNueva(context, notif)
                            }
                        }
                }
            }

            // Limpia caché local y elimina productos/publicaciones de la comunidad anterior al cambiar de comunidad
            LaunchedEffect(Unit) {
                var uidPrevio = ""
                var comunidadPreviaId = ""

                app.userRepository.observarUsuarioActual().collect { usuario ->
                    val uidActualObs = usuario?.uid.orEmpty()
                    val nuevaComunidadId = usuario?.comunidadId.orEmpty()
                    val esAdmin = usuario?.esAdministradorFincas == true

                    // Si cambia de cuenta en el mismo dispositivo, limpiamos la caché local de productos
                    if (uidPrevio.isNotBlank() && uidActualObs != uidPrevio) {
                        app.mercadilloRepository.limpiarCacheLocal()
                        comunidadPreviaId = ""
                    }

                    // Si el mismo usuario cambia de una comunidad a otra
                    if (uidActualObs.isNotBlank() &&
                        uidActualObs == uidPrevio &&
                        comunidadPreviaId.isNotBlank() &&
                        comunidadPreviaId != nuevaComunidadId
                    ) {
                        val comSalienteId = comunidadPreviaId

                        // 1. Vaciar caché local de Room de la comunidad anterior
                        app.mercadilloRepository.limpiarCacheLocal()
                        app.database.publicacionDao().eliminarPorComunidad(comSalienteId)

                        // 2. Si es vecino (no admin), borrar en Firestore sus productos
                        //    y publicaciones de la comunidad anterior (y liberar sus reservas pendientes)
                        if (!esAdmin) {
                            app.mercadilloRepository.eliminarProductosDeUsuarioEnComunidad(
                                comunidadId = comSalienteId,
                                usuarioUid = uidActualObs
                            )
                            app.publicacionRepository.eliminarPublicacionesDeUsuarioEnComunidad(
                                comunidadId = comSalienteId,
                                usuarioUid = uidActualObs
                            )
                        }
                    }

                    uidPrevio = uidActualObs
                    if (uidActualObs.isNotBlank()) {
                        comunidadPreviaId = nuevaComunidadId
                    }
                }
            }

            val navController = rememberNavController()

            val entradaPilaNavegacion = navController.currentBackStackEntryAsState()
            val destinoActual = entradaPilaNavegacion.value?.destination
            val mostrarBarraInferior = destinoActual != null &&
                !destinoActual.hasRoute<InicioSesion>() &&
                !destinoActual.hasRoute<RegistroNuevo>() &&
                !destinoActual.hasRoute<Publicar>() &&
                !destinoActual.hasRoute<BuscarComunidad>()

            RadioPatioTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (mostrarBarraInferior) {
                            NavigationBar {
                                // 1. Item Inicio
                                NavigationBarItem(
                                    selected = destinoActual?.hasRoute<Inicio>() == true,
                                    onClick = {
                                        navController.navigate(Inicio) {
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") }
                                )

                                // 2. Item Mercadillo
                                NavigationBarItem(
                                    selected = destinoActual?.hasRoute<Mercadillo>() == true,
                                    onClick = {
                                        navController.navigate(Mercadillo) {
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            Icons.Outlined.ShoppingBag,
                                            contentDescription = "Mercadillo"
                                        )
                                    }
                                )

                                // 3. Item Vecinos
                                NavigationBarItem(
                                    selected = destinoActual?.hasRoute<Vecinos>() == true,
                                    onClick = {
                                        navController.navigate(Vecinos) {
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            Icons.Outlined.Groups,
                                            contentDescription = "Vecinos"
                                        )
                                    }
                                )

                                // 4. Item Eventos
                                NavigationBarItem(
                                    selected = destinoActual?.hasRoute<Eventos>() == true,
                                    onClick = {
                                        navController.navigate(Eventos) {
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            Icons.Outlined.CalendarMonth,
                                            contentDescription = "Eventos"
                                        )
                                    }
                                )

                                // 5. Item Perfil
                                NavigationBarItem(
                                    selected = destinoActual?.hasRoute<Perfil>() == true,
                                    onClick = {
                                        navController.navigate(Perfil) {
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            Icons.Outlined.Person,
                                            contentDescription = "Perfil"
                                        )
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    AppNavHost(
                        navController = navController,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}