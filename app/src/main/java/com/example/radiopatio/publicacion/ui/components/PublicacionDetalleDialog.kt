package com.example.radiopatio.publicacion.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.radiopatio.data.PublicacionEntidad
import com.example.radiopatio.ui.DiceBearAvatars
import kotlinx.coroutines.delay

@Composable
fun PublicacionDetalleDialog(
    publicacion: PublicacionEntidad,
    usuarioUidActual: String = "",
    onMeGustaClick: () -> Unit = {},
    avatarUrl: String = "",
    onDismiss: () -> Unit
) {
    val esMiPublicacion = usuarioUidActual.isNotBlank() &&
            publicacion.autorUid.isNotBlank() &&
            publicacion.autorUid == usuarioUidActual

    // Calculamos si el usuario actual ya le dio me gusta
    val haDadoMeGusta = usuarioUidActual.isNotBlank() &&
            publicacion.likesUids.split(",").contains(usuarioUidActual)

    val modeloAvatar = avatarUrl.trim().ifBlank {
        DiceBearAvatars.construirUrl(
            seed = publicacion.autorUid.trim().ifBlank {
                publicacion.autor.ifBlank { publicacion.inicial }
            },
            estilo = "avataaars",
            tamanoPx = 160
        )
    }

    var ahoraMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(publicacion.timestamp) {
        ahoraMillis = System.currentTimeMillis()
        while (true) {
            delay(60_000L)
            ahoraMillis = System.currentTimeMillis()
        }
    }

    val textoTiempo = formatearTiempoDetalle(
        timestampMillis = publicacion.timestamp,
        fallback = publicacion.tiempoYUbica,
        ahoraMillis = ahoraMillis
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false // Permite que ocupe toda la pantalla
        )
    ) {
        Scaffold(
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Publicación",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF133E54)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFF4F6F8))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = Color(0xFF64748B)
                        )
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(Color.White)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                // Cabecera del Autor
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0F8A5F)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = publicacion.inicial,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        AsyncImage(
                            model = modeloAvatar,
                            contentDescription = "Avatar de ${publicacion.autor}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = publicacion.autor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        if (textoTiempo.isNotBlank()) {
                            Text(
                                text = textoTiempo,
                                fontSize = 13.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Contenido ampliado completo
                Text(
                    text = publicacion.contenido,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = Color(0xFF334155)
                )

                Spacer(modifier = Modifier.height(30.dp))
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Spacer(modifier = Modifier.height(16.dp))

                // Barra de interacción (Me gusta / Comentarios)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .then(
                                if (!esMiPublicacion) Modifier.clickable { onMeGustaClick() } else Modifier
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (haDadoMeGusta) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Me gusta",
                            tint = if (haDadoMeGusta) Color.Red else Color(0xFF64748B)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${publicacion.meGusta} Me gusta",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (haDadoMeGusta) Color.Red else Color(0xFF64748B)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comentarios",
                            tint = Color(0xFF64748B)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${publicacion.comentarios} Comentarios",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
        }
    }
}

private fun formatearTiempoDetalle(
    timestampMillis: Long,
    fallback: String,
    ahoraMillis: Long
): String {
    if (timestampMillis <= 0L) return fallback

    val diferenciaMs = (ahoraMillis - timestampMillis).coerceAtLeast(0L)
    val segundos = diferenciaMs / 1000L
    val minutos = segundos / 60L
    val horas = minutos / 60L
    val dias = horas / 24L

    return when {
        segundos < 60L -> "Ahora mismo"
        minutos < 60L -> "Hace $minutos min"
        horas < 24L -> "Hace $horas h"
        dias == 1L -> "Ayer"
        else -> "Hace $dias d"
    }
}