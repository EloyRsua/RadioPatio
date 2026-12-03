package com.example.radiopatio.comunidad.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.radiopatio.comunidad.model.Comunidad

@Composable
fun TarjetaComunidadBuscador(
    comunidad: Comunidad,
    esSeleccionada: Boolean,
    esCoincidenciaCodigo: Boolean = false,
    etiquetaAccion: String,
    esSecundaria: Boolean = false,
    habilitado: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = habilitado) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (esSeleccionada) ComunidadColores.VerdeSuave else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = SolidColor(
                when {
                    esSeleccionada -> ComunidadColores.VerdeAccion
                    esCoincidenciaCodigo -> ComunidadColores.VerdeOscuro
                    else -> ComunidadColores.BordeSuave
                }
            )
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (esCoincidenciaCodigo) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ComunidadColores.VerdeSuave)
                ) {
                    Text(
                        text = "Coincidencia directa · Código ${comunidad.codigoCompartible}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ComunidadColores.VerdeOscuro,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (esSeleccionada) Color.White else ComunidadColores.VerdeSuave),
                    contentAlignment = Alignment.Center
                ) {
                    if (comunidad.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = comunidad.photoUrl,
                            contentDescription = comunidad.nombre,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Apartment,
                            contentDescription = null,
                            tint = ComunidadColores.VerdeOscuro,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = comunidad.nombre,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ComunidadColores.AzulPrincipal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = Color(0xFF607D8B),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = comunidad.direccionCompleta(),
                            fontSize = 12.sp,
                            color = Color(0xFF546E7A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (esSeleccionada) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Seleccionada",
                        tint = ComunidadColores.VerdeOscuro,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (esSecundaria) ComunidadColores.VerdeSuave else ComunidadColores.AzulPrincipal)
                    ) {
                        Text(
                            text = etiquetaAccion,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (esSecundaria) ComunidadColores.VerdeOscuro else Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (comunidad.descripcion.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = comunidad.descripcion,
                    fontSize = 12.sp,
                    color = Color(0xFF455A64),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EtiquetaComunidad(
                    icono = Icons.Outlined.Apartment,
                    texto = comunidad.tipoNormalizado
                )
                if (comunidad.esEdificio && comunidad.numeroPisos > 0) {
                    EtiquetaComunidad(
                        icono = Icons.Outlined.Apartment,
                        texto = "${comunidad.numeroPisos} piso${if (comunidad.numeroPisos == 1) "" else "s"}"
                    )
                }
                EtiquetaComunidad(
                    icono = Icons.Outlined.Groups,
                    texto = "${comunidad.totalVecinos} vecino${if (comunidad.totalVecinos == 1) "" else "s"}"
                )
            }
        }
    }
}

@Composable
private fun EtiquetaComunidad(
    icono: ImageVector,
    texto: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFF1F5F9))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = ComunidadColores.AzulPrincipal,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = texto,
            fontSize = 11.sp,
            color = ComunidadColores.AzulPrincipal,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun EstadoSinComunidades(
    textoBusqueda: String,
    hayFiltrosActivos: Boolean,
    puedeCrearComunidad: Boolean,
    onLimpiarFiltros: () -> Unit,
    onCrearComunidad: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.SearchOff,
            contentDescription = null,
            tint = Color(0xFF90A4AE),
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "No encontramos comunidades",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = ComunidadColores.AzulPrincipal,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when {
                hayFiltrosActivos -> "Prueba con otros términos de búsqueda o limpia los filtros activos."
                puedeCrearComunidad -> "Da de alta la primera comunidad desde aquí."
                else -> "Solo los administradores de fincas pueden dar de alta nuevas comunidades."
            },
            fontSize = 13.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hayFiltrosActivos) {
                OutlinedButton(
                    onClick = onLimpiarFiltros,
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Text("Limpiar filtros", color = ComunidadColores.AzulPrincipal, fontSize = 12.sp)
                }
            }
            if (puedeCrearComunidad) {
                Button(
                    onClick = onCrearComunidad,
                    colors = ButtonDefaults.buttonColors(containerColor = ComunidadColores.VerdeOscuro),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (textoBusqueda.isNotBlank()) {
                            "Crear \"${textoBusqueda.trim().take(18)}\""
                        } else {
                            "Crear comunidad"
                        },
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
