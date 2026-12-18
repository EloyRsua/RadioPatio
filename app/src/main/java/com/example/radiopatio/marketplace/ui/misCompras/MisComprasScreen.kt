package com.example.radiopatio.marketplace.ui.misCompras

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.radiopatio.RadioPatioApplication
import com.example.radiopatio.marketplace.ui.principal.components.TarjetaProducto

private val AzulPrincipal = Color(0xFF133E54)
private val VerdePrincipal = Color(0xFF0F8A5F)
private val TextoSecundario = Color(0xFF64748B)
private val FondoApp = Color(0xFFF8FAFC)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisComprasScreen(
    onVolver: () -> Unit,
    onProductoClick: (String) -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as RadioPatioApplication

    val viewModel: MisComprasViewModel = viewModel(
        factory = MisComprasViewModelFactory(
            mercadilloRepository = app.mercadilloRepository,
            userRepository = app.userRepository
        )
    )

    val uiState = viewModel.uiState

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mis Compras",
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(FondoApp)
        ) {
            if (!uiState.cargando && uiState.compras.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FiltroMisCompras.entries.forEach { filtro ->
                        val seleccionado = uiState.filtroSeleccionado == filtro
                        FilterChip(
                            selected = seleccionado,
                            onClick = { viewModel.onFiltroChange(filtro) },
                            label = {
                                Text(
                                    text = filtro.etiqueta,
                                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VerdePrincipal.copy(alpha = 0.15f),
                                selectedLabelColor = VerdePrincipal
                            )
                        )
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.cargando -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = AzulPrincipal
                        )
                    }
                    uiState.comprasFiltradas.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingBag,
                                contentDescription = null,
                                tint = Color.LightGray,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (uiState.compras.isEmpty()) {
                                    "Aún no tienes compras ni préstamos"
                                } else {
                                    "No hay artículos en esta categoría"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                lineHeight = 24.sp,
                                color = AzulPrincipal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Aquí aparecerán los artículos que compres o pidas prestados en el mercadillo de tu comunidad.",
                                color = TextoSecundario,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    else -> {
                        val filasDeProductos = uiState.comprasFiltradas.chunked(2)
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filasDeProductos) { fila ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (producto in fila) {
                                        TarjetaProducto(
                                            producto = producto,
                                            currentUid = viewModel.currentUid,
                                            esAdmin = uiState.esAdmin,
                                            onClick = { onProductoClick(producto.id) },
                                            onFavoritoClick = { viewModel.toggleFavorito(producto) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (fila.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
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