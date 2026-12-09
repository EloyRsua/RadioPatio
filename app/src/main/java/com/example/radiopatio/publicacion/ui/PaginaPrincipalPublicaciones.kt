package com.example.radiopatio.publicacion.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.radiopatio.R
import com.example.radiopatio.RadioPatioApplication
import com.example.radiopatio.data.PublicacionEntidad
import com.example.radiopatio.informacionUsuario.model.Usuario
import com.example.radiopatio.publicacion.model.Publicacion
import com.example.radiopatio.publicacion.ui.components.PublicacionDetalleDialog
import com.example.radiopatio.publicacion.ui.components.TarjetaPublicacion
import com.example.radiopatio.ui.theme.RadioPatioTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun PaginaPrincipal(
    modifier: Modifier = Modifier,
    publicacionIdInicial: String? = null,
    onPublicacionInicialConsumida: () -> Unit = {},
    onIrACrearPublicacion: () -> Unit = {},
    onIrAComunidad: () -> Unit = {},
    onIrANotificaciones: () -> Unit = {},
    viewModel: PublicacionViewModel = viewModel(
        factory = PublicacionViewModelFactory(
            publicacionDao = (LocalContext.current.applicationContext as RadioPatioApplication).database.publicacionDao(),
            comunidadDao = (LocalContext.current.applicationContext as RadioPatioApplication).database.comunidadDao()
        )
    )
) {
    val context = LocalContext.current
    val currentUser = FirebaseAuth.getInstance().currentUser
    var notificacionesNoLeidas by remember { mutableIntStateOf(0) }

    DisposableEffect(currentUser?.uid) {
        val uid = currentUser?.uid
        if (uid.isNullOrBlank()) {
            return@DisposableEffect onDispose {}
        }
        val registration = FirebaseFirestore.getInstance()
            .collection("notificaciones")
            .whereEqualTo("destinatarioUid", uid)
            .whereEqualTo("leida", false)
            .addSnapshotListener { snapshot, _ ->
                notificacionesNoLeidas = snapshot?.size() ?: 0
            }
        onDispose {
            registration.remove()
        }
    }

    val errorMsg = viewModel.uiState.errorMensaje
    LaunchedEffect(errorMsg) {
        errorMsg?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.onLimpiarError()
        }
    }

    PaginaPrincipalContent(
        uiState = viewModel.uiState,
        modifier = modifier,
        publicacionIdInicial = publicacionIdInicial,
        onPublicacionInicialConsumida = onPublicacionInicialConsumida,
        onTextoBusquedaChange = viewModel::onTextoBusquedaChange,
        onIrACrearPublicacion = onIrACrearPublicacion,
        onIrAComunidad = onIrAComunidad,
        onIrANotificaciones = onIrANotificaciones,
        notificacionesNoLeidas = notificacionesNoLeidas,
        onEliminarPublicacion = viewModel::eliminarPublicacion,
        onToggleMeGusta = viewModel::toggleMeGusta
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PaginaPrincipalContent(
    uiState: PublicacionUiState,
    modifier: Modifier = Modifier,
    publicacionIdInicial: String? = null,
    onPublicacionInicialConsumida: () -> Unit = {},
    onTextoBusquedaChange: (String) -> Unit = {},
    onIrACrearPublicacion: () -> Unit = {},
    onIrAComunidad: () -> Unit = {},
    onIrANotificaciones: () -> Unit = {},
    notificacionesNoLeidas: Int = 0,
    onEliminarPublicacion: (PublicacionEntidad) -> Unit = {},
    onToggleMeGusta: (PublicacionEntidad) -> Unit = {}
) {
    var mostrarBuscador by remember { mutableStateOf(false) }

    var publicacionSeleccionadaId by remember { mutableStateOf<String?>(null) }
    val publicacionSeleccionada = uiState.publicacionesFiltradas.find {
        it.firestoreId.ifBlank { "local-${it.id}" } == publicacionSeleccionadaId
    }
    val publicacionesVisibles = uiState.publicacionesFiltradas
    val uidActual = uiState.usuarioActual?.uid.orEmpty()
    val fotoUsuarioActual = uiState.usuarioActual?.photoUrl.orEmpty()

    LaunchedEffect(uidActual) {
        publicacionSeleccionadaId = null
    }

    LaunchedEffect(publicacionIdInicial, publicacionesVisibles) {
        if (!publicacionIdInicial.isNullOrBlank() &&
            publicacionesVisibles.any { it.firestoreId == publicacionIdInicial }
        ) {
            publicacionSeleccionadaId = publicacionIdInicial
            onPublicacionInicialConsumida()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            BarraSuperior(
                nombreComunidad = uiState.comunidadNombre,
                buscadorActivo = mostrarBuscador,
                onToggleBuscador = {
                    mostrarBuscador = !mostrarBuscador
                    if (!mostrarBuscador) onTextoBusquedaChange("")
                },
                onIrANotificaciones = onIrANotificaciones,
                notificacionesNoLeidas = notificacionesNoLeidas
            )
        },
        floatingActionButton = {
            if (uiState.comunidadIdActual.isNotBlank()) {
                FloatingActionButton(
                    onClick = onIrACrearPublicacion,
                    containerColor = Color(0xFF389F82),
                    contentColor = Color.White,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(4.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Nueva publicación")
                }
            }
        }
    ) { rellenoInterior ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF9FAFB))
                .padding(rellenoInterior)
        ) {
            when {
                uiState.cargando -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFF389F82)
                    )
                }

                uiState.comunidadIdActual.isBlank() -> {
                    SinComunidadTablonCard(
                        tieneSolicitudPendiente = uiState.usuarioActual?.solicitudesPendientesComunidades?.isNotEmpty() == true,
                        onIrAComunidad = onIrAComunidad,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            AnimatedVisibility(visible = mostrarBuscador) {
                                OutlinedTextField(
                                    value = uiState.textoBusqueda,
                                    onValueChange = onTextoBusquedaChange,
                                    placeholder = {
                                        Text(
                                            text = "Buscar avisos en el tablón...",
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    trailingIcon = {
                                        if (uiState.textoBusqueda.isNotBlank()) {
                                            IconButton(onClick = { onTextoBusquedaChange("") }) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Limpiar")
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                            }
                        }

                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 2.dp)
                            ) {
                                CampoCrearPublicacion(onCrearClick = onIrACrearPublicacion)
                            }
                        }

                        stickyHeader {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF9FAFB))
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                NoticiaFijada(nombreComunidad = uiState.comunidadNombre)
                            }
                        }

                        if (publicacionesVisibles.isEmpty()) {
                            item {
                                EstadoTablonVacio(
                                    hayBusqueda = uiState.textoBusqueda.isNotBlank(),
                                    onCrearClick = onIrACrearPublicacion
                                )
                            }
                        } else {
                            items(
                                items = publicacionesVisibles,
                                key = { pub ->
                                    pub.firestoreId.ifBlank { "local-${pub.id}" }
                                }
                            ) { entidad ->
                                val idPublicacion = entidad.firestoreId.ifBlank { "local-${entidad.id}" }
                                val esMiPublicacion = uidActual.isNotBlank() && entidad.autorUid == uidActual
                                val avatarAutor = uiState.avataresPorUid[entidad.autorUid]
                                    .orEmpty()
                                    .ifBlank { if (esMiPublicacion) fotoUsuarioActual else "" }
                                val seedAutor = entidad.autorUid.ifBlank { entidad.autor }

                                key(uidActual, idPublicacion, avatarAutor) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        val leGusta = uidActual.isNotBlank() && entidad.likesUids.split(",").contains(uidActual)

                                        TarjetaPublicacion(
                                            publicacion = Publicacion(
                                                autor = entidad.autor,
                                                inicial = entidad.inicial,
                                                fechaCreacion = entidad.timestamp,
                                                contenido = entidad.contenido,
                                                meGusta = entidad.meGusta,
                                                comentarios = entidad.comentarios
                                            ),
                                            avatarUrl = avatarAutor,
                                            seedAvatar = seedAutor,
                                            esMiPublicacion = esMiPublicacion,
                                            leGusta = leGusta,
                                            onMeGustaClick = {
                                                onToggleMeGusta(entidad)
                                            },
                                            onEliminarClick = {
                                                onEliminarPublicacion(entidad)
                                            },
                                            modifier = Modifier.clickable {
                                                publicacionSeleccionadaId = idPublicacion
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Diálogo a pantalla completa con el detalle de la publicación seleccionada
        publicacionSeleccionada?.let { entidad ->
            val esMioDetalle = uidActual.isNotBlank() && entidad.autorUid == uidActual
            val avatarDetalle = uiState.avataresPorUid[entidad.autorUid]
                .orEmpty()
                .ifBlank { if (esMioDetalle) fotoUsuarioActual else "" }

            PublicacionDetalleDialog(
                publicacion = entidad,
                avatarUrl = avatarDetalle,
                usuarioUidActual = uidActual,
                onMeGustaClick = {
                    onToggleMeGusta(entidad)
                },
                onDismiss = {
                    publicacionSeleccionadaId = null
                }
            )
        }
    }
}

@Composable
private fun BarraSuperior(
    nombreComunidad: String,
    buscadorActivo: Boolean,
    onToggleBuscador: () -> Unit,
    onIrANotificaciones: () -> Unit = {},
    notificacionesNoLeidas: Int = 0
) {
    Surface(shadowElevation = 2.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_radiopatio),
                contentDescription = "Logo Radio Patio",
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "RadioPatio",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF133E54)
                )
                if (nombreComunidad.isNotBlank()) {
                    Text(
                        text = nombreComunidad,
                        fontSize = 11.sp,
                        color = Color(0xFF0F8A5F),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onToggleBuscador) {
                Icon(
                    imageVector = if (buscadorActivo) Icons.Outlined.Close else Icons.Outlined.Search,
                    contentDescription = "Buscar",
                    tint = Color(0xFF133E54)
                )
            }

            // Notificaciones con Badge
            BadgedBox(
                badge = {
                    if (notificacionesNoLeidas > 0) {
                        Badge(
                            containerColor = Color(0xFFEF4444),
                            contentColor = Color.White
                        ) {
                            Text(
                                text = if (notificacionesNoLeidas > 99) "+99" else notificacionesNoLeidas.toString(),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            ) {
                IconButton(onClick = onIrANotificaciones) {
                    Icon(
                        Icons.Outlined.Notifications,
                        contentDescription = "Avisos",
                        tint = Color(0xFF133E54)
                    )
                }
            }
        }
    }
}

@Composable
private fun NoticiaFijada(nombreComunidad: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFEAF5EC))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "📌 TABLÓN COMUNITARIO",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F8A5F),
                maxLines = 1
            )
            Text(
                text = nombreComunidad.ifBlank { "En directo" },
                fontSize = 11.sp,
                color = Color(0xFF0F8A5F),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Espacio exclusivo de tu comunidad",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            color = Color(0xFF1A1A1A),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Comparte avisos, consultas y noticias en tiempo real únicamente con tus vecinos.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = Color(0xFF455A64),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CampoCrearPublicacion(
    onCrearClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFECEFF1), RoundedCornerShape(12.dp))
            .clickable { onCrearClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "¿Qué quieres compartir hoy con tu comunidad?",
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = Color.Gray,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = "Crear publicación",
            tint = Color(0xFF389F82),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SinComunidadTablonCard(
    onIrAComunidad: () -> Unit,
    modifier: Modifier = Modifier,
    tieneSolicitudPendiente: Boolean = false,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.Apartment,
                contentDescription = null,
                tint = Color(0xFF0F8A5F),
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (tieneSolicitudPendiente) {
                    "Solicitud pendiente de verificación"
                } else {
                    "Sin comunidad asignada"
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF133E54),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (tieneSolicitudPendiente) {
                    "Tu acceso al tablón se activará en cuanto el administrador de tu comunidad verifique y acepte tu solicitud."
                } else {
                    "Para ver y publicar avisos en el tablón, selecciona o solicita unirte a tu comunidad en la pestaña Vecinos."
                },
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onIrAComunidad,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F8A5F)),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text("Ir a Vecinos y Comunidad", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun EstadoTablonVacio(
    hayBusqueda: Boolean,
    onCrearClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.Forum,
            contentDescription = null,
            tint = Color(0xFF90A4AE),
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (hayBusqueda) "Sin resultados" else "Aún no hay publicaciones en tu comunidad",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF133E54),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (hayBusqueda) {
                "Prueba con otro término de búsqueda."
            } else {
                "Sé el primero en compartir un aviso con tus vecinos."
            },
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )
        if (!hayBusqueda) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onCrearClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF389F82)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Crear publicación", fontSize = 12.sp)
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PaginaPrincipalPreview() {
    val ahora = System.currentTimeMillis()
    val usuarioEjemplo = Usuario(
        nombre = "Lucía Fernández",
        inicial = "L",
        vivienda = "Portal 1, 4ºC",
        email = "lucia@radiopatio.com",
        telefono = "",
        uid = "u_lucia",
        comunidadId = "com_1",
        comunidadNombre = "Residencial Montecerrao"
    )
    val publicacionesEjemplo = listOf(
        PublicacionEntidad(
            id = 1,
            firestoreId = "p1",
            comunidadId = "com_1",
            autorUid = "u_lucia",
            autor = "Lucía Fernández",
            inicial = "L",
            tiempoYUbica = "",
            contenido = "¡Buenas vecin@s! Este sábado organizamos una quedada en el parque.",
            meGusta = 24,
            comentarios = 6,
            timestamp = ahora - 2 * 3_600_000L
        ),
        PublicacionEntidad(
            id = 2,
            firestoreId = "p2",
            comunidadId = "com_1",
            autorUid = "u_carlos",
            autor = "Carlos Ruiz",
            inicial = "C",
            tiempoYUbica = "",
            contenido = "¿Alguien sabe a qué hora vienen a revisar la caldera?",
            meGusta = 4,
            comentarios = 8,
            timestamp = ahora - 5 * 3_600_000L
        )
    )
    RadioPatioTheme {
        PaginaPrincipalContent(
            uiState = PublicacionUiState(
                comunidadIdActual = "com_1",
                comunidadNombre = "Residencial Montecerrao",
                usuarioActual = usuarioEjemplo,
                publicacionesTotales = publicacionesEjemplo,
                cargando = false
            )
        )
    }
}