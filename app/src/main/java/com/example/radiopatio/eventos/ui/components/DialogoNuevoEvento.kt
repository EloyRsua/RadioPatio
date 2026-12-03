package com.example.radiopatio.eventos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.radiopatio.eventos.model.CategoriaEvento
import com.example.radiopatio.eventos.model.Evento
import java.time.LocalDate

/**
 * Diálogo modal para proponer un nuevo evento a la comunidad.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoNuevoEvento(
    diaInicial: LocalDate,
    organizadorInicial: String = "Vecino RadioPatio",
    creandoEvento: Boolean = false,
    onDismiss: () -> Unit,
    onCrearEvento: (Evento) -> Unit
) {
    var titulo by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf(CategoriaEvento.FIESTAS) }
    var hora by remember { mutableStateOf("18:00 - 20:00") }
    var ubicacion by remember { mutableStateOf("") }
    var organizador by remember(organizadorInicial) { mutableStateOf(organizadorInicial) }
    var descripcion by remember { mutableStateOf("") }
    var diaSeleccionado by remember { mutableStateOf(diaInicial) }

    AlertDialog(
        onDismissRequest = { if (!creandoEvento) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.EventAvailable,
                    contentDescription = null,
                    tint = Color(0xFF389F82),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Proponer Evento",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF133E54)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text("Título de la actividad *", fontSize = 12.sp) },
                    placeholder = { Text("Ej: Quedada de juegos de mesa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Categoría:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CategoriaEvento.entries.filter { it != CategoriaEvento.TODOS }) { cat ->
                        FilterChip(
                            selected = categoria == cat,
                            onClick = { categoria = cat },
                            label = { Text("${cat.emoji} ${cat.nombre}", fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = ubicacion,
                    onValueChange = { ubicacion = it },
                    label = { Text("Lugar / Ubicación *", fontSize = 12.sp) },
                    placeholder = { Text("Ej: Parque del Oeste o Portal 3") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { diaSeleccionado = diaSeleccionado.minusDays(1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Día anterior", tint = Color(0xFF133E54))
                    }
                    OutlinedTextField(
                        value = "${diaSeleccionado.dayOfMonth}/${diaSeleccionado.monthValue}/${diaSeleccionado.year}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Fecha", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { diaSeleccionado = diaSeleccionado.plusDays(1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Día siguiente", tint = Color(0xFF133E54))
                    }
                }

                OutlinedTextField(
                    value = hora,
                    onValueChange = { hora = it },
                    label = { Text("Horario", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text("Descripción / Detalles", fontSize = 12.sp) },
                    placeholder = { Text("Explica en qué consiste el evento y qué deben traer los vecinos.") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!creandoEvento && titulo.isNotBlank() && ubicacion.isNotBlank()) {
                        val nuevoEvento = Evento(
                            id = "evt-${System.currentTimeMillis()}",
                            titulo = titulo.trim(),
                            descripcion = descripcion.ifBlank { "Evento organizado por vecinos del barrio." },
                            fecha = diaSeleccionado,
                            hora = hora.ifBlank { "Por determinar" },
                            ubicacion = ubicacion.trim(),
                            categoria = categoria,
                            organizador = organizador,
                            asistentes = 1,
                            asistiendoUsuario = true,
                            recordatorioActivado = false,
                            esDestacado = false
                        )
                        onCrearEvento(nuevoEvento)
                    }
                },
                enabled = !creandoEvento && titulo.isNotBlank() && ubicacion.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF389F82))
            ) {
                if (creandoEvento) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Publicar Evento")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !creandoEvento
            ) {
                Text("Cancelar", color = Color.Gray)
            }
        }
    )
}
