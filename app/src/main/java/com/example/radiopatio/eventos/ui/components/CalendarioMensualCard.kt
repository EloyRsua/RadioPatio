package com.example.radiopatio.eventos.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.radiopatio.eventos.model.Evento
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Cabecera con selector de mes y botones anterior / siguiente / hoy.
 */
@Composable
fun SelectorMesHeader(
    mesActual: YearMonth,
    onMesAnterior: () -> Unit,
    onMesSiguiente: () -> Unit,
    onIrAHoy: () -> Unit
) {
    val nombreMes = mesActual.month.getDisplayName(TextStyle.FULL, Locale("es", "ES"))
        .replaceFirstChar { it.uppercase() }
    val anio = mesActual.year

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$nombreMes $anio",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF133E54)
            )
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(
                onClick = onIrAHoy,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.textButtonColors(
                    containerColor = Color(0xFFEAF5EC),
                    contentColor = Color(0xFF0F8A5F)
                ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(26.dp)
            ) {
                Text(
                    text = "Hoy",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Row {
            IconButton(
                onClick = onMesAnterior,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Filled.ChevronLeft,
                    contentDescription = "Mes anterior",
                    tint = Color(0xFF133E54)
                )
            }
            IconButton(
                onClick = onMesSiguiente,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = "Mes siguiente",
                    tint = Color(0xFF133E54)
                )
            }
        }
    }
}

/**
 * Tarjeta mensual que contiene la cuadrícula con los días de la semana y los días del mes.
 */
@Composable
fun TarjetaCalendarioMensual(
    mesActual: YearMonth,
    hoy: LocalDate,
    diaSeleccionado: LocalDate?,
    diasConEventos: Map<Int, List<Evento>>,
    onSeleccionarDia: (LocalDate) -> Unit
) {
    val diasSemana = listOf("L", "M", "X", "J", "V", "S", "D")
    val primerDiaMes = mesActual.atDay(1)
    val totalDiasMes = mesActual.lengthOfMonth()
    val offsetPrimerDia = primerDiaMes.dayOfWeek.value - 1

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(Color(0xFFECEFF1)))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                diasSemana.forEachIndexed { index, dia ->
                    val esFinDeSemana = index >= 5
                    Text(
                        text = dia,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (esFinDeSemana) Color(0xFFE65100) else Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val totalCeldas = offsetPrimerDia + totalDiasMes
            val totalFilas = (totalCeldas + 6) / 7

            for (fila in 0 until totalFilas) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    for (columna in 0..6) {
                        val celdaIndex = fila * 7 + columna
                        val numeroDia = celdaIndex - offsetPrimerDia + 1

                        if (numeroDia in 1..totalDiasMes) {
                            val fechaCelda = mesActual.atDay(numeroDia)
                            val esSeleccionado = diaSeleccionado == fechaCelda
                            val esHoy = fechaCelda == hoy
                            val eventosDelDia = diasConEventos[numeroDia].orEmpty()

                            CeldaDiaCalendario(
                                dia = numeroDia,
                                esSeleccionado = esSeleccionado,
                                esHoy = esHoy,
                                eventos = eventosDelDia,
                                onClick = { onSeleccionarDia(fechaCelda) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Celda individual de cada día en el calendario.
 */
@Composable
private fun CeldaDiaCalendario(
    dia: Int,
    esSeleccionado: Boolean,
    esHoy: Boolean,
    eventos: List<Evento>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fondoColor by animateColorAsState(
        targetValue = when {
            esSeleccionado -> Color(0xFF133E54)
            esHoy -> Color(0xFFEAF5EC)
            else -> Color.Transparent
        },
        label = "fondoDia"
    )

    val textoColor by animateColorAsState(
        targetValue = when {
            esSeleccionado -> Color.White
            esHoy -> Color(0xFF0F8A5F)
            else -> Color(0xFF263238)
        },
        label = "textoDia"
    )

    Column(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(fondoColor)
            .then(
                if (esHoy && !esSeleccionado) {
                    Modifier.border(1.dp, Color(0xFF389F82), RoundedCornerShape(10.dp))
                } else Modifier
            )
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = dia.toString(),
            fontSize = 13.sp,
            fontWeight = if (esSeleccionado || esHoy) FontWeight.Bold else FontWeight.Normal,
            color = textoColor
        )

        if (eventos.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                eventos.take(3).forEach { evento ->
                    val colorPunto = if (esSeleccionado) Color(0xFF389F82) else evento.categoria.colorTexto
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .padding(horizontal = 0.5.dp)
                            .clip(CircleShape)
                            .background(colorPunto)
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
