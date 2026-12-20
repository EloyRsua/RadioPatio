package com.example.radiopatio.marketplace.ui.detalleProducto

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.radiopatio.RadioPatioApplication
import com.example.radiopatio.marketplace.model.CategoriaProducto
import com.example.radiopatio.marketplace.model.EstadoProducto
import com.example.radiopatio.marketplace.model.Producto
import com.example.radiopatio.mensajeria.model.Conversacion
import com.example.radiopatio.mensajeria.ui.ChatViewModel
import kotlinx.coroutines.delay

private val AzulPrincipal = Color(0xFF133E54)
private val VerdeBoton = Color(0xFF0F8A5F)
private val TextoPrincipal = Color(0xFF0F172A)
private val TextoSecundario = Color(0xFF64748B)
private val FondoApp = Color(0xFFF8FAFC)

@Composable
fun DetalleProductoScreen(
    productoId: String,
    chatViewModel: ChatViewModel,
    onIrAChat: () -> Unit,
    onVolver: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as RadioPatioApplication

    val viewModel: DetalleProductoViewModel = viewModel(
        factory = DetalleProductoViewModelFactory(
            productoId = productoId,
            mercadilloRepository = app.mercadilloRepository,
            userRepository = app.userRepository
        )
    )

    val uiState = viewModel.uiState

    LaunchedEffect(uiState.mensaje) {
        val msg = uiState.mensaje
        if (msg != null) {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.limpiarMensaje()
        }
    }

    DetalleProductoContent(
        uiState = uiState,
        onVolver = onVolver,
        onComprarOPrestar = { viewModel.onComprarOPrestar() },
        onEliminarProducto = {
            viewModel.onEliminarProducto(
                onEliminado = {
                    Toast.makeText(context, "Anuncio eliminado", Toast.LENGTH_SHORT).show()
                    onVolver()
                }
            )
        },
        onPinInputChange = { viewModel.onPinInputChange(it) },
        onConfirmarEntregaConPin = { viewModel.onConfirmarEntregaConPin() },
        onToggleFavorito = { viewModel.toggleFavorito() },
        onContactarVendedor = {
            val prod = uiState.producto ?: return@DetalleProductoContent
            val precioTexto = if (prod.esParaComprar) prod.precio else "Préstamo (${prod.diasPrestamo} días)"
            val imagenUrl = prod.fotos.firstOrNull().orEmpty()
            val vendedorFinalUid = prod.vendedorUid.ifBlank { prod.vendedorUid }

            chatViewModel.abrirChatConProducto(
                productoId = prod.id.ifBlank { productoId },
                productoTitulo = prod.titulo,
                productoPrecio = precioTexto,
                productoImagenUrl = imagenUrl,
                vendedorUid = vendedorFinalUid,
                vendedorNombre = prod.vendedorNombre.ifBlank { "Vecino" },
                comunidadId = prod.comunidadId,
                onChatListo = {
                    onIrAChat()
                }
            )
        },
        onContactarInteresado = { compUid, compNombre ->
            val prod = uiState.producto ?: return@DetalleProductoContent
            if (compUid.isBlank()) return@DetalleProductoContent
            val precioTexto = if (prod.esParaComprar) prod.precio else "Préstamo (${prod.diasPrestamo} días)"
            val imagenUrl = prod.fotos.firstOrNull().orEmpty()

            chatViewModel.abrirChatConProducto(
                productoId = prod.id.ifBlank { productoId },
                productoTitulo = prod.titulo,
                productoPrecio = precioTexto,
                productoImagenUrl = imagenUrl,
                vendedorUid = prod.vendedorUid,
                vendedorNombre = prod.vendedorNombre.ifBlank { "Vecino" },
                compradorUid = compUid,
                compradorNombre = compNombre.ifBlank { "Vecino" },
                comunidadId = prod.comunidadId,
                onChatListo = {
                    onIrAChat()
                }
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleProductoContent(
    uiState: DetalleProductoUiState,
    onVolver: () -> Unit,
    onComprarOPrestar: () -> Unit,
    onEliminarProducto: () -> Unit = {},
    onPinInputChange: (String) -> Unit,
    onConfirmarEntregaConPin: () -> Unit,
    onContactarVendedor: () -> Unit = {},
    onContactarInteresado: (String, String) -> Unit = { _, _ -> },
    onToggleFavorito: () -> Unit
) {
    var mostrarDialogoConfirmarCompra by remember { mutableStateOf(false) }
    var mostrarDialogoEliminar by remember { mutableStateOf(false) }
    // Índice de la foto abierta en el visor a pantalla completa; null si está cerrado
    var indiceFotoAmpliada by remember { mutableStateOf<Int?>(null) }

    val fechaCreacionProducto = uiState.producto?.fechaCreacion ?: 0L
    var ahoraMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(fechaCreacionProducto) {
        ahoraMillis = System.currentTimeMillis()
        while (true) {
            delay(60_000L)
            ahoraMillis = System.currentTimeMillis()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Detalle del Artículo",
                        fontWeight = FontWeight.Bold,
                        color = AzulPrincipal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = AzulPrincipal
                        )
                    }
                },
                actions = {
                    val producto = uiState.producto

                    if (producto != null) {
                        val totalLikes = producto.likes.size

                        if (uiState.esPropietario || uiState.esAdmin) {
                            if (totalLikes > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(end = 16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = Color(0xFFE53935),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$totalLikes",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = AzulPrincipal
                                    )
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                if (totalLikes > 0) {
                                    Text(
                                        text = "$totalLikes",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (uiState.esFavorito) Color(0xFFE53935) else AzulPrincipal
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                }
                                IconButton(onClick = onToggleFavorito) {
                                    Icon(
                                        imageVector = if (uiState.esFavorito) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = if (uiState.esFavorito) "Quitar de favoritos" else "Añadir a favoritos",
                                        tint = if (uiState.esFavorito) Color(0xFFE53935) else AzulPrincipal
                                    )
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { paddingValues ->
        if (uiState.cargando) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = VerdeBoton)
            }
        } else if (uiState.producto == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text("No se ha encontrado el producto", color = TextoSecundario)
            }
        } else {
            val producto = uiState.producto
            val ubicacion = producto.ubicacion.trim()
            val textoPublicado = formatearTiempoPublicacionDetalle(
                fechaCreacionMillis = producto.fechaCreacion,
                fallbackUbicacionYTiempo = producto.ubicacionYTiempo,
                ahoraMillis = ahoraMillis
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(FondoApp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (producto.fotos.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .background(Color(0xFFF1F5F9)),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        // Se usa itemsIndexed para abrir el visor exactamente en la foto pulsada
                        itemsIndexed(producto.fotos) { index, fotoUrl ->
                            AsyncImage(
                                model = fotoUrl,
                                contentDescription = producto.titulo,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(260.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { indiceFotoAmpliada = index }
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(Color(0xFFE2E8F0)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingBag,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(64.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Título y precio adaptados al ancho disponible
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = producto.titulo.trim(),
                            fontSize = 21.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold,
                            softWrap = true,
                            color = AzulPrincipal,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (producto.esParaComprar) producto.precio.trim() else "Préstamo (${producto.diasPrestamo} días)",
                            fontSize = 18.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.Bold,
                            softWrap = true,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            color = VerdeBoton,
                            modifier = Modifier.widthIn(max = 140.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    BadgeEstadoDetalle(producto.estado)

                    Spacer(modifier = Modifier.height(16.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilaCaracteristica("Categoría", producto.categoriaProducto.nombre)
                            if (producto.marca.isNotBlank()) FilaCaracteristica("Marca", producto.marca)
                            if (producto.color.isNotBlank()) FilaCaracteristica("Color", producto.color)
                            if (producto.estadoUso.isNotBlank()) FilaCaracteristica("Condición", producto.estadoUso)
                            if (ubicacion.isNotBlank()) FilaCaracteristica("Ubicación", ubicacion)
                            if (textoPublicado.isNotBlank()) FilaCaracteristica("Publicado", textoPublicado)
                            if (!producto.esParaComprar) {
                                FilaCaracteristica("Duración del préstamo", "${producto.diasPrestamo} días")
                                if (producto.fechaDevolucion.isNotBlank()) {
                                    FilaCaracteristica("Fecha de devolución", producto.fechaDevolucion)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Descripción",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        color = TextoPrincipal,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = producto.descripcion.trim().ifBlank { "El propietario no ha añadido descripción." },
                        fontSize = 14.sp,
                        color = TextoSecundario,
                        lineHeight = 21.sp,
                        softWrap = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    when {
                        uiState.esComprador && producto.estado == EstadoProducto.EN_ENTREGA -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Color(0xFFB45309))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Plazo de entrega: quedan ${uiState.diasRestantes} días",
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 20.sp,
                                            color = Color(0xFFB45309),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = "Cuando quedes con el vecino y recibas el artículo en mano, pídele su código PIN de 4 dígitos e introdúcelo aquí. Si vence el plazo sin validarlo, la reserva se cancelará automáticamente.",
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        softWrap = true,
                                        color = Color(0xFF78350F),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))

                                    OutlinedTextField(
                                        value = uiState.pinInput,
                                        onValueChange = onPinInputChange,
                                        label = { Text("Código PIN de 4 dígitos") },
                                        placeholder = { Text("Ej: 4821") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Lock,
                                                contentDescription = null,
                                                tint = AzulPrincipal
                                            )
                                        },
                                        isError = uiState.errorPin != null,
                                        supportingText = {
                                            if (uiState.errorPin != null) {
                                                Text(
                                                    text = uiState.errorPin,
                                                    color = Color(0xFFB91C1C),
                                                    fontWeight = FontWeight.SemiBold,
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White,
                                            errorContainerColor = Color.White,
                                            focusedBorderColor = VerdeBoton,
                                            focusedLabelColor = VerdeBoton
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Button(
                                        onClick = onConfirmarEntregaConPin,
                                        enabled = uiState.pinInput.length == 4 && !uiState.validandoPin,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = VerdeBoton)
                                    ) {
                                        if (uiState.validandoPin) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Validar PIN y confirmar recepción",
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 18.sp,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        uiState.esPropietario && producto.estado == EstadoProducto.EN_ENTREGA -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = null,
                                            tint = AzulPrincipal,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (producto.esParaComprar) "¡Artículo vendido!" else "¡Préstamo solicitado!",
                                            fontWeight = FontWeight.Bold,
                                            color = AzulPrincipal,
                                            fontSize = 16.sp,
                                            lineHeight = 22.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    val compradorTexto = producto.compradorNombre.ifBlank { "Un vecino" }
                                    val pisoTexto = if (producto.compradorPiso.isNotBlank()) " · ${producto.compradorPiso}" else ""

                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Entregar a:",
                                                fontSize = 13.sp,
                                                lineHeight = 18.sp,
                                                color = TextoSecundario
                                            )
                                            Text(
                                                text = "$compradorTexto$pisoTexto",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                lineHeight = 19.sp,
                                                softWrap = true,
                                                textAlign = TextAlign.End,
                                                color = AzulPrincipal,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.5.dp, AzulPrincipal),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp)
                                        ) {
                                            Text(
                                                text = "CÓDIGO PIN DE ENTREGA",
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextoSecundario,
                                                letterSpacing = 1.sp,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = producto.codigoEntrega.ifBlank { "----" },
                                                fontSize = 30.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = AzulPrincipal,
                                                letterSpacing = 8.sp,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Díselo al comprador únicamente cuando le entregues el artículo en persona.",
                                                fontSize = 11.sp,
                                                lineHeight = 16.sp,
                                                softWrap = true,
                                                color = TextoSecundario,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = "Tienes ${uiState.diasRestantes} días para realizar la entrega antes de que caduque la reserva.",
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        softWrap = true,
                                        color = TextoSecundario,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        !uiState.esPropietario && !uiState.esAdmin && producto.estado == EstadoProducto.DISPONIBLE -> {
                            Button(
                                onClick = { mostrarDialogoConfirmarCompra = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VerdeBoton),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (producto.esParaComprar) "Comprar Artículo (${producto.precio})" else "Solicitar Préstamo",
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    softWrap = true,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        !uiState.esPropietario && !uiState.esComprador && producto.estado == EstadoProducto.EN_ENTREGA -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Color(0xFFB45309))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Artículo Reservado", fontWeight = FontWeight.Bold, lineHeight = 20.sp, color = Color(0xFFB45309))
                                        Text(
                                            text = "Este artículo está en proceso de entrega con otro vecino.",
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            softWrap = true,
                                            color = Color(0xFF78350F)
                                        )
                                    }
                                }
                            }
                        }

                        producto.estado == EstadoProducto.VENDIDO ||
                                producto.estado == EstadoProducto.PRESTADO ||
                                producto.estado == EstadoProducto.DEVUELTO -> {
                            Surface(
                                color = Color(0xFFDCFCE7),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (producto.estado == EstadoProducto.PRESTADO) {
                                        "✓ Artículo entregado en préstamo (devolución: ${producto.fechaDevolucion.ifBlank { "acordada" }})"
                                    } else {
                                        "✓ Transacción finalizada con éxito"
                                    },
                                    color = Color(0xFF15803D),
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 20.sp,
                                    softWrap = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                )
                            }
                        }
                    }

                    if (uiState.esAdmin) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = Color(0xFFFEF2F2),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFECACA)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Modo Administrador",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                    color = Color(0xFF991B1B)
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "Los administradores no pueden comprar ni solicitar préstamos, pero puedes retirar este anuncio si incumple las normas de la comunidad.",
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    softWrap = true,
                                    color = Color(0xFF7F1D1D),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = { mostrarDialogoEliminar = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 46.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C))
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))

                                    Text("Eliminar anuncio", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (!uiState.esPropietario && (producto.estado == EstadoProducto.DISPONIBLE || producto.estado == EstadoProducto.EN_ENTREGA)) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onContactarVendedor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, AzulPrincipal),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulPrincipal)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (producto.esParaComprar) "Contactar con el vendedor" else "Contactar con el prestador",
                                fontWeight = FontWeight.Bold,
                                lineHeight = 19.sp,
                                softWrap = true,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (uiState.esPropietario) {
                        val chatsInteresados = if (uiState.conversacionesProducto.isNotEmpty()) {
                            uiState.conversacionesProducto
                        } else if (producto.compradorUid.isNotBlank()) {
                            listOf(
                                Conversacion(
                                    compradorUid = producto.compradorUid,
                                    compradorNombre = producto.compradorNombre.ifBlank { "Vecino" }
                                )
                            )
                        } else {
                            emptyList()
                        }

                        if (chatsInteresados.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Chats de interesados (${chatsInteresados.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                color = AzulPrincipal,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                chatsInteresados.forEach { conv ->
                                    val compUid = conv.compradorUid
                                    val nombreVecino = conv.compradorNombre.ifBlank { "Vecino" }
                                    if (compUid.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { onContactarInteresado(compUid, nombreVecino) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.5.dp, AzulPrincipal),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulPrincipal)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Chatear con $nombreVecino",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    lineHeight = 19.sp,
                                                    softWrap = true
                                                )
                                                if (conv.ultimoMensaje.isNotBlank()) {
                                                    Text(
                                                        text = conv.ultimoMensaje,
                                                        fontSize = 12.sp,
                                                        lineHeight = 16.sp,
                                                        color = TextoSecundario,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Muestra el diálogo de imagen ampliada si hay un índice activo y fotos disponibles
    val fotoIndice = indiceFotoAmpliada
    val fotosActuales = uiState.producto?.fotos.orEmpty()
    if (fotoIndice != null && fotosActuales.isNotEmpty()) {
        VisorImagenDialog(
            imagenes = fotosActuales,
            indiceInicial = fotoIndice.coerceIn(0, fotosActuales.lastIndex),
            onDismiss = { indiceFotoAmpliada = null }
        )
    }

    if (mostrarDialogoConfirmarCompra) {
        val plazo = uiState.producto?.plazoDiasEntrega ?: 7
        AlertDialog(
            onDismissRequest = { mostrarDialogoConfirmarCompra = false },
            title = {
                Text(
                    "Confirmar ${if (uiState.producto?.esParaComprar == true) "Compra" else "Préstamo"}",
                    fontWeight = FontWeight.Bold,
                    color = AzulPrincipal
                )
            },
            text = {
                Text(
                    text = if (uiState.producto?.esParaComprar == true)
                        "¿Quieres reservar este artículo? Se generará un PIN de entrega y dispondréis de $plazo días para completar el intercambio."
                    else
                        "¿Quieres solicitar el préstamo de este artículo? Dispondréis de $plazo días para la entrega con PIN y podrás usarlo durante ${uiState.producto?.diasPrestamo ?: 7} días.",
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoConfirmarCompra = false
                        onComprarOPrestar()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeBoton)
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoConfirmarCompra = false }) {
                    Text("Cancelar", color = TextoSecundario)
                }
            }
        )
    }

    if (mostrarDialogoEliminar) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoEliminar = false },
            title = {
                Text("Eliminar anuncio", fontWeight = FontWeight.Bold, color = AzulPrincipal)
            },
            text = {
                Text(
                    text = "¿Seguro que quieres eliminar \"${uiState.producto?.titulo.orEmpty()}\" por considerarlo inadecuado? Esta acción no se puede deshacer.",
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarDialogoEliminar = false
                        onEliminarProducto()
                    }
                ) {
                    Text("Eliminar", color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoEliminar = false }) {
                    Text("Cancelar", color = TextoSecundario)
                }
            }
        )
    }
}

/**
 * Visor a pantalla completa con desplazamiento horizontal para ver las fotos del artículo.
 */
@Composable
private fun VisorImagenDialog(
    imagenes: List<String>,
    indiceInicial: Int,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = indiceInicial) { imagenes.size }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                AsyncImage(
                    model = imagenes[page],
                    contentDescription = "Imagen ${page + 1} de ${imagenes.size}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Contador superior solo cuando el artículo tiene más de una foto
            if (imagenes.size > 1) {
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 20.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${imagenes.size}",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Botón para cerrar el visor y volver al detalle
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar visor",
                    tint = Color.White
                )
            }
        }
    }
}

private fun formatearTiempoPublicacionDetalle(
    fechaCreacionMillis: Long,
    fallbackUbicacionYTiempo: String,
    ahoraMillis: Long
): String {
    if (fechaCreacionMillis > 0L) {
        val diffMs = (ahoraMillis - fechaCreacionMillis).coerceAtLeast(0L)
        val segundos = diffMs / 1000L
        val minutos = segundos / 60L
        val horas = minutos / 60L
        val dias = horas / 24L

        return when {
            segundos < 60L -> "Hace unos segundos"
            minutos < 60L -> "Hace $minutos min"
            horas < 24L -> "Hace $horas h"
            dias == 1L -> "Ayer"
            else -> "Hace $dias d"
        }
    }

    val partes = fallbackUbicacionYTiempo.split(" · ")
    return if (partes.size > 1) partes.last().trim() else ""
}

@Composable
private fun FilaCaracteristica(clave: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = clave,
            color = TextoSecundario,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            softWrap = true,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = valor.trim(),
            color = TextoPrincipal,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            softWrap = true,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun BadgeEstadoDetalle(estado: EstadoProducto) {
    val (fondo, texto) = when (estado) {
        EstadoProducto.DISPONIBLE -> Color(0xFFDCFCE7) to Color(0xFF15803D)
        EstadoProducto.EN_ENTREGA -> Color(0xFFFEF3C7) to Color(0xFFB45309)
        EstadoProducto.VENDIDO -> Color(0xFFEFF6FF) to Color(0xFF1D4ED8)
        EstadoProducto.PRESTADO -> Color(0xFFF3E8FF) to Color(0xFF7E22CE)
        EstadoProducto.DEVUELTO -> Color(0xFFEFF6FF) to Color(0xFF0F8A5F)
    }

    Surface(color = fondo, shape = RoundedCornerShape(16.dp)) {
        Text(
            text = estado.etiqueta,
            color = texto,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DetalleProductoContentPreview() {
    DetalleProductoContent(
        uiState = DetalleProductoUiState(
            cargando = false,
            producto = Producto(
                titulo = "Taladro Percutor Bosch",
                precio = "35€",
                ubicacion = "Portal 2, 3ºB",
                fechaCreacion = System.currentTimeMillis() - 7_200_000L,
                categoriaProducto = CategoriaProducto.HERRAMIENTAS,
                descripcion = "En perfecto estado, incluye brocas y maletín.",
                marca = "Bosch",
                estadoUso = "Como nuevo",
                estado = EstadoProducto.DISPONIBLE
            ),
            esPropietario = false
        ),
        onVolver = {},
        onComprarOPrestar = {},
        onPinInputChange = {},
        onConfirmarEntregaConPin = {},
        onToggleFavorito = {}
    )
}