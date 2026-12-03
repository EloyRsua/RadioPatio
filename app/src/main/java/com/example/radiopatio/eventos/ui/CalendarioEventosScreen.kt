package com.example.radiopatio.eventos.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.radiopatio.RadioPatioApplication
import com.example.radiopatio.eventos.model.CategoriaEvento
import com.example.radiopatio.eventos.model.DatosEjemploEventos
import com.example.radiopatio.eventos.model.Evento
import com.example.radiopatio.eventos.ui.components.DialogoNuevoEvento
import com.example.radiopatio.eventos.ui.components.SelectorMesHeader
import com.example.radiopatio.eventos.ui.components.TarjetaCalendarioMensual
import com.example.radiopatio.eventos.ui.components.TarjetaEvento
import com.example.radiopatio.ui.theme.RadioPatioTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Screen (Stateful): Conecta la interfaz del Calendario con [CalendarioViewModel]
 * sincronizado en tiempo real con Cloud Firestore y filtrado por comunidad.
 */
@Composable
fun CalendarioEventosScreen(
    onIrAComunidad: () -> Unit = {},
    barraInferior: @Composable () -> Unit = {},
    viewModel: CalendarioViewModel = crearCalendarioViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(uiState.errorMensaje) {
        uiState.errorMensaje?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.onLimpiarError()
        }
    }

    CalendarioEventosContent(
        uiState = uiState,
        onMesAnterior = viewModel::onMesAnterior,
        onMesSiguiente = viewModel::onMesSiguiente,
        onIrAHoy = viewModel::onIrAHoy,
        onSeleccionarDia = viewModel::onSeleccionarDia,
        onLimpiarFiltroDia = viewModel::onLimpiarFiltroDia,
        onSeleccionarCategoria = viewModel::onSeleccionarCategoria,
        onToggleAsistencia = viewModel::onToggleAsistencia,
        onToggleRecordatorio = viewModel::onToggleRecordatorio,
        onAbrirDialogoNuevoEvento = viewModel::onAbrirDialogoNuevoEvento,
        onCerrarDialogoNuevoEvento = viewModel::onCerrarDialogoNuevoEvento,
        onCrearEvento = viewModel::onCrearEvento,
        onIrAComunidad = onIrAComunidad,
        barraInferior = barraInferior
    )
}

@Composable
private fun crearCalendarioViewModel(): CalendarioViewModel {
    val app = LocalContext.current.applicationContext as RadioPatioApplication
    return viewModel(
        factory = CalendarioViewModelFactory(
            userRepository = app.userRepository,
            calendarioRepository = app.calendarioRepository,
            comunidadRepository = app.comunidadRepository
        )
    )
}

/**
 * Content (Stateless): Responsable exclusivamente de representar la UI a partir del [uiState] recibido.
 * No gestiona estado propio. Todos los eventos se emiten hacia el exterior mediante funciones lambda.
 */
@Composable
fun CalendarioEventosContent(
    uiState: CalendarioUiState,
    onMesAnterior: () -> Unit,
    onMesSiguiente: () -> Unit,
    onIrAHoy: () -> Unit,
    onSeleccionarDia: (LocalDate) -> Unit,
    onLimpiarFiltroDia: () -> Unit,
    onSeleccionarCategoria: (CategoriaEvento) -> Unit,
    onToggleAsistencia: (String) -> Unit,
    onToggleRecordatorio: (String) -> Unit,
    onAbrirDialogoNuevoEvento: () -> Unit,
    onCerrarDialogoNuevoEvento: () -> Unit,
    onCrearEvento: (Evento) -> Unit,
    onIrAComunidad: () -> Unit = {},
    barraInferior: @Composable () -> Unit = {}
) {
    val eventosFiltrados = uiState.eventosFiltrados
    val diasConEventos = uiState.diasConEventos
    val tieneComunidad = uiState.comunidadActualId.isNotBlank()

    Scaffold(
        topBar = {
            BarraSuperiorEventos(
                nombreComunidad = uiState.comunidadNombre
            )
        },
        bottomBar = barraInferior,
        floatingActionButton = {
            if (tieneComunidad) {
                FloatingActionButton(
                    onClick = onAbrirDialogoNuevoEvento,
                    containerColor = Color(0xFF389F82),
                    contentColor = Color.White,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(4.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Proponer Evento")
                }
            }
        }
    ) { relleno ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF9FAFB))
                .padding(relleno)
        ) {
            when {
                uiState.cargando -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFF389F82)
                    )
                }

                !tieneComunidad -> {
                    SinComunidadEventosCard(
                        onIrAComunidad = onIrAComunidad,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            SelectorMesHeader(
                                mesActual = uiState.mesActual,
                                onMesAnterior = onMesAnterior,
                                onMesSiguiente = onMesSiguiente,
                                onIrAHoy = onIrAHoy
                            )
                        }

                        item {
                            TarjetaCalendarioMensual(
                                mesActual = uiState.mesActual,
                                hoy = uiState.fechaHoy,
                                diaSeleccionado = uiState.diaSeleccionado,
                                diasConEventos = diasConEventos,
                                onSeleccionarDia = onSeleccionarDia
                            )
                        }

                        item {
                            FiltroCategoriasEventos(
                                categoriaSeleccionada = uiState.categoriaSeleccionada,
                                onCategoriaSeleccionada = onSeleccionarCategoria
                            )
                        }

                        item {
                            EncabezadoListaEventos(
                                mesActual = uiState.mesActual,
                                diaSeleccionado = uiState.diaSeleccionado,
                                totalEventos = eventosFiltrados.size,
                                onLimpiarFiltroDia = onLimpiarFiltroDia
                            )
                        }

                        if (eventosFiltrados.isEmpty()) {
                            item {
                                EstadoEventosVacio(
                                    onProponerEvento = onAbrirDialogoNuevoEvento,
                                    onVerTodos = onLimpiarFiltroDia
                                )
                            }
                        } else {
                            items(eventosFiltrados, key = { it.id }) { evento ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                ) {
                                    TarjetaEvento(
                                        evento = evento,
                                        onToggleAsistencia = { onToggleAsistencia(evento.id) },
                                        onToggleRecordatorio = { onToggleRecordatorio(evento.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.mostrarDialogoNuevoEvento) {
        val diaPorDefecto = uiState.diaSeleccionado ?: if (YearMonth.from(uiState.fechaHoy) == uiState.mesActual) {
            uiState.fechaHoy
        } else {
            uiState.mesActual.atDay(1)
        }
        DialogoNuevoEvento(
            diaInicial = diaPorDefecto,
            organizadorInicial = uiState.usuarioActual?.nombre?.takeIf { it.isNotBlank() } ?: "Vecino RadioPatio",
            creandoEvento = uiState.creandoEvento,
            onDismiss = onCerrarDialogoNuevoEvento,
            onCrearEvento = onCrearEvento
        )
    }
}

@Composable
private fun EncabezadoListaEventos(
    mesActual: YearMonth,
    diaSeleccionado: LocalDate?,
    totalEventos: Int,
    onLimpiarFiltroDia: () -> Unit
) {
    val nombreMes = mesActual.month
        .getDisplayName(TextStyle.FULL, Locale("es", "ES"))
        .replaceFirstChar { it.uppercase() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = if (diaSeleccionado != null) {
                    "Eventos del ${diaSeleccionado.dayOfMonth} de $nombreMes"
                } else {
                    "Todos los eventos de $nombreMes"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color(0xFF133E54)
            )
            Text(
                text = "$totalEventos actividad${if (totalEventos == 1) "" else "es"} disponible${if (totalEventos == 1) "" else "s"}",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }

        if (diaSeleccionado != null) {
            TextButton(
                onClick = onLimpiarFiltroDia,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Ver todo el mes",
                    fontSize = 12.sp,
                    color = Color(0xFF389F82),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SinComunidadEventosCard(
    onIrAComunidad: () -> Unit,
    modifier: Modifier = Modifier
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
                imageVector = Icons.Outlined.EventAvailable,
                contentDescription = null,
                tint = Color(0xFF0F8A5F),
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Calendario exclusivo de tu comunidad",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF133E54),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Selecciona o crea tu comunidad en la pestaña Vecinos para consultar y proponer actividades vecinales.",
                fontSize = 13.sp,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarraSuperiorEventos(nombreComunidad: String = "") {
    Column {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
            title = {
                Column {
                    Text(
                        text = "Calendario de Eventos",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF133E54)
                    )
                    Text(
                        text = if (nombreComunidad.isNotBlank()) {
                            "Actividades en $nombreComunidad"
                        } else {
                            "Actividades y avisos de la comunidad"
                        },
                        fontSize = 11.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        )
        HorizontalDivider(color = Color(0xFFECEFF1))
    }
}

@Composable
private fun FiltroCategoriasEventos(
    categoriaSeleccionada: CategoriaEvento,
    onCategoriaSeleccionada: (CategoriaEvento) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(CategoriaEvento.entries) { categoria ->
            val esActivo = categoriaSeleccionada == categoria

            FilterChip(
                selected = esActivo,
                onClick = { onCategoriaSeleccionada(categoria) },
                shape = RoundedCornerShape(20.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White,
                    selectedContainerColor = Color(0xFF133E54),
                    labelColor = Color(0xFF37474F),
                    selectedLabelColor = Color.White
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = esActivo,
                    borderColor = Color(0xFFECEFF1)
                ),
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = categoria.emoji, fontSize = 13.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = categoria.nombre,
                            fontSize = 12.sp,
                            fontWeight = if (esActivo) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun EstadoEventosVacio(
    onProponerEvento: () -> Unit,
    onVerTodos: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Color(0xFFEAEFF2)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.EventBusy,
                contentDescription = null,
                tint = Color(0xFF133E54),
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Sin eventos en esta fecha",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF133E54)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "No hay actividades comunitarias programadas con los filtros actuales.",
            fontSize = 12.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onVerTodos,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Ver todo el mes", fontSize = 12.sp, color = Color(0xFF133E54))
            }

            Button(
                onClick = onProponerEvento,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF389F82)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Proponer", fontSize = 12.sp)
            }
        }
    }
}

@Preview(name = "Calendario con Eventos", showBackground = true, showSystemUi = true)
@Composable
fun CalendarioEventosContentPreview() {
    RadioPatioTheme {
        CalendarioEventosContent(
            uiState = CalendarioUiState(
                comunidadActualId = "com_preview",
                comunidadNombre = "Residencial Montecerrao",
                listaEventos = DatosEjemploEventos.obtenerEventos("com_preview"),
                cargando = false
            ),
            onMesAnterior = {},
            onMesSiguiente = {},
            onIrAHoy = {},
            onSeleccionarDia = {},
            onLimpiarFiltroDia = {},
            onSeleccionarCategoria = {},
            onToggleAsistencia = {},
            onToggleRecordatorio = {},
            onAbrirDialogoNuevoEvento = {},
            onCerrarDialogoNuevoEvento = {},
            onCrearEvento = {}
        )
    }
}

@Preview(name = "Calendario Sin Eventos", showBackground = true)
@Composable
fun CalendarioEventosVacioPreview() {
    RadioPatioTheme {
        CalendarioEventosContent(
            uiState = CalendarioUiState(
                comunidadActualId = "com_preview",
                comunidadNombre = "Residencial Montecerrao",
                listaEventos = emptyList(),
                diaSeleccionado = LocalDate.now(),
                cargando = false
            ),
            onMesAnterior = {},
            onMesSiguiente = {},
            onIrAHoy = {},
            onSeleccionarDia = {},
            onLimpiarFiltroDia = {},
            onSeleccionarCategoria = {},
            onToggleAsistencia = {},
            onToggleRecordatorio = {},
            onAbrirDialogoNuevoEvento = {},
            onCerrarDialogoNuevoEvento = {},
            onCrearEvento = {}
        )
    }
}
