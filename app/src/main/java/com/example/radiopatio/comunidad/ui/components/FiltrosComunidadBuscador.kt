package com.example.radiopatio.comunidad.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.radiopatio.comunidad.ui.BuscadorComunidadesUiState
import com.example.radiopatio.comunidad.ui.OrdenComunidad

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperiorBuscadorComunidades(
    modoRegistro: Boolean,
    puedeCrearComunidad: Boolean,
    resultados: Int,
    total: Int,
    onVolver: () -> Unit,
    onNuevaComunidad: () -> Unit
) {
    Column {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
            navigationIcon = {
                IconButton(onClick = onVolver) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = ComunidadColores.AzulPrincipal
                    )
                }
            },
            title = {
                Column {
                    Text(
                        text = if (modoRegistro) "Elige tu comunidad" else "Buscar comunidad",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = ComunidadColores.AzulPrincipal
                    )
                    Text(
                        text = "$resultados de $total comunidades disponibles",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            },
            actions = {
                if (puedeCrearComunidad) {
                    TextButton(onClick = onNuevaComunidad) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = ComunidadColores.VerdeOscuro,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Nueva",
                            color = ComunidadColores.VerdeOscuro,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        )
        HorizontalDivider(color = ComunidadColores.BordeSuave)
    }
}

@Composable
fun FilaChipsFiltrosRapidos(
    uiState: BuscadorComunidadesUiState,
    onTipoSeleccionadoChange: (String) -> Unit,
    onCiudadSeleccionadaChange: (String) -> Unit,
    onOrdenSeleccionadoChange: (OrdenComunidad) -> Unit
) {
    var menuOrdenAbierto by remember { mutableStateOf(false) }
    var menuCiudadAbierto by remember { mutableStateOf(false) }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            Box {
                FilterChip(
                    selected = uiState.ordenSeleccionado != OrdenComunidad.RELEVANCIA,
                    onClick = { menuOrdenAbierto = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(uiState.ordenSeleccionado.etiqueta, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ComunidadColores.VerdeSuave,
                        selectedLabelColor = ComunidadColores.VerdeOscuro,
                        selectedLeadingIconColor = ComunidadColores.VerdeOscuro
                    )
                )

                DropdownMenu(
                    expanded = menuOrdenAbierto,
                    onDismissRequest = { menuOrdenAbierto = false },
                    modifier = Modifier.background(Color.White)
                ) {
                    OrdenComunidad.entries.forEach { orden ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = orden.etiqueta,
                                    fontWeight = if (orden == uiState.ordenSeleccionado) FontWeight.Bold else FontWeight.Normal,
                                    color = if (orden == uiState.ordenSeleccionado) {
                                        ComunidadColores.VerdeOscuro
                                    } else {
                                        ComunidadColores.AzulPrincipal
                                    }
                                )
                            },
                            onClick = {
                                onOrdenSeleccionadoChange(orden)
                                menuOrdenAbierto = false
                            }
                        )
                    }
                }
            }
        }

        if (uiState.ciudadesDisponibles.size > 1) {
            item {
                Box {
                    FilterChip(
                        selected = uiState.ciudadSeleccionada != "Todas",
                        onClick = { menuCiudadAbierto = true },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (uiState.ciudadSeleccionada == "Todas") {
                                    "Ciudad"
                                } else {
                                    uiState.ciudadSeleccionada
                                },
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ComunidadColores.VerdeSuave,
                            selectedLabelColor = ComunidadColores.VerdeOscuro
                        )
                    )

                    DropdownMenu(
                        expanded = menuCiudadAbierto,
                        onDismissRequest = { menuCiudadAbierto = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        uiState.ciudadesDisponibles.forEach { ciudad ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = ciudad,
                                        fontWeight = if (ciudad == uiState.ciudadSeleccionada) FontWeight.Bold else FontWeight.Normal,
                                        color = if (ciudad == uiState.ciudadSeleccionada) {
                                            ComunidadColores.VerdeOscuro
                                        } else {
                                            ComunidadColores.AzulPrincipal
                                        }
                                    )
                                },
                                onClick = {
                                    onCiudadSeleccionadaChange(ciudad)
                                    menuCiudadAbierto = false
                                }
                            )
                        }
                    }
                }
            }
        }

        items(uiState.tiposDisponibles) { tipo ->
            val seleccionado = tipo == uiState.tipoSeleccionado
            FilterChip(
                selected = seleccionado,
                onClick = { onTipoSeleccionadoChange(tipo) },
                label = { Text(tipo, fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ComunidadColores.AzulPrincipal,
                    selectedLabelColor = Color.White
                )
            )
        }
    }
}

@Composable
fun PanelFiltrosAvanzados(
    uiState: BuscadorComunidadesUiState,
    onCiudadSeleccionadaChange: (String) -> Unit,
    onOrdenSeleccionadoChange: (OrdenComunidad) -> Unit,
    onLimpiarFiltros: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, ComunidadColores.BordeSuave, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Opciones de filtrado",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = ComunidadColores.AzulPrincipal
            )
            if (uiState.hayFiltrosActivos) {
                Text(
                    text = "Restablecer",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ComunidadColores.VerdeOscuro,
                    modifier = Modifier.clickable { onLimpiarFiltros() }
                )
            }
        }

        if (uiState.ciudadesDisponibles.size > 1) {
            Text(
                text = "Ciudad",
                fontSize = 11.sp,
                color = Color.Gray,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(uiState.ciudadesDisponibles) { ciudad ->
                    FilterChip(
                        selected = uiState.ciudadSeleccionada == ciudad,
                        onClick = { onCiudadSeleccionadaChange(ciudad) },
                        label = { Text(ciudad, fontSize = 11.sp) }
                    )
                }
            }
        }

        Text(
            text = "Ordenar resultados por",
            fontSize = 11.sp,
            color = Color.Gray,
            fontWeight = FontWeight.SemiBold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(OrdenComunidad.entries) { orden ->
                FilterChip(
                    selected = uiState.ordenSeleccionado == orden,
                    onClick = { onOrdenSeleccionadoChange(orden) },
                    label = { Text(orden.etiqueta, fontSize = 11.sp) }
                )
            }
        }
    }
}
