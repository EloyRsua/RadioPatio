package com.example.radiopatio.comunidad.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.radiopatio.RadioPatioApplication
import com.example.radiopatio.comunidad.model.Comunidad
import com.example.radiopatio.comunidad.ui.components.BarraSuperiorBuscadorComunidades
import com.example.radiopatio.comunidad.ui.components.ComunidadColores
import com.example.radiopatio.comunidad.ui.components.DialogoSolicitarAdmin
import com.example.radiopatio.comunidad.ui.components.DialogoSolicitarIngresoVecino
import com.example.radiopatio.comunidad.ui.components.EstadoSinComunidades
import com.example.radiopatio.comunidad.ui.components.FilaChipsFiltrosRapidos
import com.example.radiopatio.comunidad.ui.components.PanelFiltrosAvanzados
import com.example.radiopatio.comunidad.ui.components.TarjetaComunidadBuscador
import com.example.radiopatio.ui.theme.RadioPatioTheme

/**
 * Ventana unificada de búsqueda y filtrado de comunidades, compartida tanto en el flujo
 * de registro de nueva cuenta como al cambiar de comunidad desde Vecinos.
 */
@Composable
fun BuscadorComunidadesScreen(
    modoRegistro: Boolean,
    esAdministradorRegistro: Boolean = false,
    comunidadPreseleccionadaId: String = "",
    onVolver: () -> Unit,
    onComunidadSeleccionadaEnRegistro: (Comunidad, Boolean) -> Unit = { _, _ -> },
    onIrACrearComunidad: (String) -> Unit = {},
    onComunidadCambiada: () -> Unit = {},
    viewModel: BuscadorComunidadesViewModel = crearBuscadorComunidadesViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var comunidadParaSolicitarAdmin by remember { mutableStateOf<Comunidad?>(null) }
    var comunidadParaSolicitarIngreso by remember { mutableStateOf<Comunidad?>(null) }
    var viviendaSolicitada by remember { mutableStateOf("") }

    LaunchedEffect(uiState.errorMensaje) {
        uiState.errorMensaje?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.onLimpiarError()
        }
    }

    LaunchedEffect(uiState.mensajeExito) {
        uiState.mensajeExito?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.onLimpiarMensajeExito()
        }
    }

    val idResaltado = if (modoRegistro) {
        comunidadPreseleccionadaId
    } else {
        uiState.comunidadActualId
    }

    val esAdminFlujo = if (modoRegistro) {
        esAdministradorRegistro
    } else {
        uiState.usuarioActual?.esAdministradorFincas == true
    }

    val puedeCrear = uiState.puedeCrearComunidad(
        modoRegistro = modoRegistro,
        esAdministradorRegistro = esAdministradorRegistro
    )

    BuscadorComunidadesContent(
        uiState = uiState,
        comunidadSeleccionadaId = idResaltado,
        modoRegistro = modoRegistro,
        esAdminFlujo = esAdminFlujo,
        puedeCrearComunidad = puedeCrear,
        onVolver = onVolver,
        onTextoBusquedaChange = viewModel::onTextoBusquedaChange,
        onTipoSeleccionadoChange = viewModel::onTipoSeleccionadoChange,
        onCiudadSeleccionadaChange = viewModel::onCiudadSeleccionadaChange,
        onOrdenSeleccionadoChange = viewModel::onOrdenSeleccionadoChange,
        onLimpiarFiltros = viewModel::onLimpiarFiltros,
        onIrACrearComunidad = {
            if (puedeCrear) {
                onIrACrearComunidad(uiState.textoBusqueda.trim())
            } else {
                Toast.makeText(
                    context,
                    "Solo los administradores de fincas pueden crear comunidades.",
                    Toast.LENGTH_LONG
                ).show()
            }
        },
        onSeleccionarComunidad = { comunidad ->
            if (modoRegistro) {
                val requiereSolicitud = esAdministradorRegistro && comunidad.administradorUid.isNotBlank()
                onComunidadSeleccionadaEnRegistro(comunidad, requiereSolicitud)
            } else {
                val usuario = uiState.usuarioActual
                val yaPertenece = usuario?.perteneceAComunidad(comunidad.id) == true ||
                    (usuario != null && comunidad.administradorUid == usuario.uid)
                val yaSolicitada = usuario != null &&
                    comunidad.id in usuario.solicitudesPendientesComunidades

                when {
                    esAdminFlujo && !yaPertenece && yaSolicitada -> {
                        Toast.makeText(
                            context,
                            "Ya tienes una solicitud pendiente en ${comunidad.nombre}.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    esAdminFlujo && !yaPertenece && comunidad.administradorUid.isNotBlank() -> {
                        comunidadParaSolicitarAdmin = comunidad
                    }
                    esAdminFlujo -> {
                        viewModel.onUnirseAComunidad(comunidad) {
                            onComunidadCambiada()
                        }
                    }
                    yaPertenece -> {
                        onComunidadCambiada()
                    }
                    yaSolicitada -> {
                        Toast.makeText(
                            context,
                            "Ya tienes una solicitud pendiente de verificación en ${comunidad.nombre}.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    else -> {
                        val viviendaActual = usuario?.vivienda
                            ?.takeIf { it.isNotBlank() && it != "Sin vivienda asignada" }
                            .orEmpty()
                        viviendaSolicitada = viviendaActual
                        comunidadParaSolicitarIngreso = comunidad
                    }
                }
            }
        }
    )

    comunidadParaSolicitarAdmin?.let { comunidadObjetivo ->
        DialogoSolicitarAdmin(
            comunidad = comunidadObjetivo,
            procesando = uiState.procesando,
            onConfirmar = {
                comunidadParaSolicitarAdmin = null
                viewModel.onUnirseAComunidad(comunidadObjetivo) {}
            },
            onDismiss = { comunidadParaSolicitarAdmin = null }
        )
    }

    comunidadParaSolicitarIngreso?.let { comunidadObjetivo ->
        DialogoSolicitarIngresoVecino(
            comunidad = comunidadObjetivo,
            viviendaSolicitada = viviendaSolicitada,
            procesando = uiState.procesando,
            onViviendaChange = { viviendaSolicitada = it },
            onConfirmar = {
                val viviendaFinal = viviendaSolicitada.trim()
                comunidadParaSolicitarIngreso = null
                viewModel.onSolicitarIngresoVecino(
                    comunidad = comunidadObjetivo,
                    viviendaIndicada = viviendaFinal
                ) {
                    onComunidadCambiada()
                }
            },
            onDismiss = { comunidadParaSolicitarIngreso = null }
        )
    }
}

@Composable
internal fun crearBuscadorComunidadesViewModel(): BuscadorComunidadesViewModel {
    val app = LocalContext.current.applicationContext as RadioPatioApplication
    return viewModel(
        factory = BuscadorComunidadesViewModelFactory(
            comunidadRepository = app.comunidadRepository,
            userRepository = app.userRepository
        )
    )
}

@Composable
fun BuscadorComunidadesContent(
    uiState: BuscadorComunidadesUiState,
    comunidadSeleccionadaId: String,
    modoRegistro: Boolean,
    esAdminFlujo: Boolean = false,
    puedeCrearComunidad: Boolean = false,
    onVolver: () -> Unit,
    onTextoBusquedaChange: (String) -> Unit,
    onTipoSeleccionadoChange: (String) -> Unit,
    onCiudadSeleccionadaChange: (String) -> Unit,
    onOrdenSeleccionadoChange: (OrdenComunidad) -> Unit,
    onLimpiarFiltros: () -> Unit,
    onIrACrearComunidad: () -> Unit,
    onSeleccionarComunidad: (Comunidad) -> Unit
) {
    var filtrosExpandidos by remember { mutableStateOf(false) }
    val comunidadesFiltradas = uiState.comunidadesFiltradas

    Scaffold(
        topBar = {
            BarraSuperiorBuscadorComunidades(
                modoRegistro = modoRegistro,
                puedeCrearComunidad = puedeCrearComunidad,
                resultados = comunidadesFiltradas.size,
                total = uiState.comunidadesTotales.size,
                onVolver = onVolver,
                onNuevaComunidad = onIrACrearComunidad
            )
        },
        floatingActionButton = {
            if (puedeCrearComunidad) {
                FloatingActionButton(
                    onClick = onIrACrearComunidad,
                    containerColor = ComunidadColores.VerdeAccion,
                    contentColor = Color.White,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(4.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Crear nueva comunidad")
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ComunidadColores.FondoPantalla)
                .padding(padding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.textoBusqueda,
                            onValueChange = onTextoBusquedaChange,
                            modifier = Modifier.weight(1f),
                            placeholder = {
                                Text(
                                    text = "Código, nombre, calle, ciudad o C.P...",
                                    fontSize = 13.sp,
                                    color = Color.Gray
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Buscar",
                                    tint = ComunidadColores.AzulPrincipal,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                if (uiState.textoBusqueda.isNotBlank()) {
                                    IconButton(onClick = { onTextoBusquedaChange("") }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Limpiar búsqueda",
                                            tint = Color.Gray,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFF8FAFC),
                                unfocusedContainerColor = Color(0xFFF8FAFC),
                                focusedBorderColor = ComunidadColores.AzulPrincipal,
                                unfocusedBorderColor = Color(0xFFD6DDE1),
                                cursorColor = ComunidadColores.AzulPrincipal
                            )
                        )

                        OutlinedIconButton(
                            onClick = { filtrosExpandidos = !filtrosExpandidos },
                            shape = RoundedCornerShape(14.dp),
                            colors = IconButtonDefaults.outlinedIconButtonColors(
                                containerColor = if (filtrosExpandidos || uiState.cantidadFiltrosActivos > 0) {
                                    ComunidadColores.VerdeSuave
                                } else {
                                    Color(0xFFF8FAFC)
                                }
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (uiState.cantidadFiltrosActivos > 0) {
                                    ComunidadColores.VerdeAccion
                                } else {
                                    Color(0xFFD6DDE1)
                                }
                            ),
                            modifier = Modifier.size(52.dp)
                        ) {
                            BadgedBox(
                                badge = {
                                    if (uiState.cantidadFiltrosActivos > 0) {
                                        Badge(containerColor = ComunidadColores.VerdeOscuro) {
                                            Text(
                                                text = "${uiState.cantidadFiltrosActivos}",
                                                fontSize = 10.sp,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Filtros avanzados",
                                    tint = if (uiState.cantidadFiltrosActivos > 0) {
                                        ComunidadColores.VerdeOscuro
                                    } else {
                                        ComunidadColores.AzulPrincipal
                                    }
                                )
                            }
                        }
                    }

                    FilaChipsFiltrosRapidos(
                        uiState = uiState,
                        onTipoSeleccionadoChange = onTipoSeleccionadoChange,
                        onCiudadSeleccionadaChange = onCiudadSeleccionadaChange,
                        onOrdenSeleccionadoChange = onOrdenSeleccionadoChange
                    )

                    AnimatedVisibility(visible = filtrosExpandidos) {
                        PanelFiltrosAvanzados(
                            uiState = uiState,
                            onCiudadSeleccionadaChange = onCiudadSeleccionadaChange,
                            onOrdenSeleccionadoChange = onOrdenSeleccionadoChange,
                            onLimpiarFiltros = onLimpiarFiltros
                        )
                    }
                }

                HorizontalDivider(color = ComunidadColores.BordeSuave)

                when {
                    uiState.cargando -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            CircularProgressIndicator(
                                modifier = Modifier.align(Alignment.Center),
                                color = ComunidadColores.VerdeAccion
                            )
                        }
                    }

                    comunidadesFiltradas.isEmpty() -> {
                        EstadoSinComunidades(
                            textoBusqueda = uiState.textoBusqueda,
                            hayFiltrosActivos = uiState.hayFiltrosActivos,
                            puedeCrearComunidad = puedeCrearComunidad,
                            onLimpiarFiltros = onLimpiarFiltros,
                            onCrearComunidad = onIrACrearComunidad
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${comunidadesFiltradas.size} comunidad${if (comunidadesFiltradas.size == 1) "" else "es"} encontrada${if (comunidadesFiltradas.size == 1) "" else "s"}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF546E7A)
                                    )
                                    if (uiState.hayFiltrosActivos) {
                                        TextButton(
                                            onClick = onLimpiarFiltros,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            Text(
                                                text = "Limpiar filtros",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ComunidadColores.VerdeOscuro
                                            )
                                        }
                                    }
                                }
                            }

                            itemsIndexed(
                                items = comunidadesFiltradas,
                                key = { index, com -> com.id.ifBlank { "com-$index-${com.nombre}" } }
                            ) { _, comunidad ->
                                val usuario = uiState.usuarioActual
                                val esActiva = comunidad.id == comunidadSeleccionadaId &&
                                    comunidadSeleccionadaId.isNotBlank()
                                val yaAdministrada = !modoRegistro &&
                                    esAdminFlujo &&
                                    usuario != null &&
                                    (usuario.perteneceAComunidad(comunidad.id) || comunidad.administradorUid == usuario.uid)
                                val yaPerteneceVecino = !modoRegistro &&
                                    !esAdminFlujo &&
                                    usuario != null &&
                                    usuario.perteneceAComunidad(comunidad.id)
                                val yaSolicitada = !modoRegistro &&
                                    usuario != null &&
                                    comunidad.id in usuario.solicitudesPendientesComunidades
                                val etiquetaAccion = when {
                                    esAdminFlujo && yaAdministrada -> "Cambiar"
                                    esAdminFlujo && yaSolicitada -> "Solicitada"
                                    esAdminFlujo && comunidad.administradorUid.isNotBlank() -> "Solicitar"
                                    esAdminFlujo -> "Administrar"
                                    modoRegistro -> "Elegir"
                                    yaPerteneceVecino -> "Actual"
                                    yaSolicitada -> "Solicitada"
                                    else -> "Solicitar"
                                }

                                TarjetaComunidadBuscador(
                                    comunidad = comunidad,
                                    esSeleccionada = esActiva,
                                    esCoincidenciaCodigo = comunidad.coincideConCodigoDirecto(uiState.textoBusqueda),
                                    etiquetaAccion = etiquetaAccion,
                                    esSecundaria = yaSolicitada || (esAdminFlujo && comunidad.administradorUid.isNotBlank() && !yaAdministrada),
                                    habilitado = !uiState.procesando,
                                    onClick = { onSeleccionarComunidad(comunidad) }
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.procesando) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = ComunidadColores.VerdeOscuro,
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = "Actualizando comunidad...",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ComunidadColores.AzulPrincipal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun BuscadorComunidadesContentPreview() {
    val comunidades = listOf(
        Comunidad(
            id = "c1",
            nombre = "Edificio Montecerrao",
            direccion = "Calle Fuertes Acevedo, 42",
            ciudad = "Oviedo",
            codigoPostal = "33006",
            descripcion = "Edificio de viviendas con garaje comunitario.",
            tipo = Comunidad.TIPO_EDIFICIO,
            numeroPisos = 6,
            totalVecinos = 28,
            codigo = "MNT42A"
        ),
        Comunidad(
            id = "c2",
            nombre = "Urbanización La Florida",
            direccion = "Paseo de la Florida, 15",
            ciudad = "Oviedo",
            codigoPostal = "33012",
            descripcion = "Urbanización familiar con pistas deportivas.",
            tipo = Comunidad.TIPO_URBANIZACION,
            totalVecinos = 42,
            codigo = "FLR15B"
        )
    )

    RadioPatioTheme {
        BuscadorComunidadesContent(
            uiState = BuscadorComunidadesUiState(
                comunidadesTotales = comunidades,
                comunidadActualId = "c1",
                cargando = false
            ),
            comunidadSeleccionadaId = "c1",
            modoRegistro = false,
            onVolver = {},
            onTextoBusquedaChange = {},
            onTipoSeleccionadoChange = {},
            onCiudadSeleccionadaChange = {},
            onOrdenSeleccionadoChange = {},
            onLimpiarFiltros = {},
            onIrACrearComunidad = {},
            onSeleccionarComunidad = {}
        )
    }
}
