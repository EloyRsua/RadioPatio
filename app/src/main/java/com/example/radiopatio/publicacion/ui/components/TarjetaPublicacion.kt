package com.example.radiopatio.publicacion.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.radiopatio.publicacion.model.Publicacion
import com.example.radiopatio.ui.DiceBearAvatars
import kotlinx.coroutines.delay

@Composable
fun TarjetaPublicacion(
    modifier: Modifier = Modifier,
    publicacion: Publicacion,
    avatarUrl: String = "",
    seedAvatar: String = "",
    esMiPublicacion: Boolean = false,
    leGusta: Boolean = false,
    onMeGustaClick: () -> Unit = {},
    onEliminarClick: () -> Unit = {},
) {
    val modeloAvatar = avatarUrl.trim().ifBlank {
        DiceBearAvatars.construirUrl(
            seed = seedAvatar.trim().ifBlank { publicacion.autor.ifBlank { publicacion.inicial } },
            estilo = "avataaars",
            tamanoPx = 128
        )
    }

    var ahoraMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(publicacion.fechaCreacion) {
        ahoraMillis = System.currentTimeMillis()
        while (true) {
            delay(60_000L)
            ahoraMillis = System.currentTimeMillis()
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Cabecera: Avatar, Autor, Tiempo y Papelera
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF133E54)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = publicacion.inicial,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    AsyncImage(
                        model = modeloAvatar,
                        contentDescription = "Avatar de ${publicacion.autor}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = publicacion.autor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val textoTiempo = publicacion.formatearTiempo(ahoraMillis)
                    if (textoTiempo.isNotBlank()) {
                        Text(
                            text = textoTiempo,
                            fontSize = 11.sp,
                            color = Color.Gray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Papelera restringida solo para publicaciones del autor
                if (esMiPublicacion) {
                    IconButton(
                        onClick = onEliminarClick,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Eliminar publicación",
                            tint = Color(0xFFE53935),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Cuerpo del mensaje completo
            Text(
                text = publicacion.contenido.trim(),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                softWrap = true,
                color = Color(0xFF263238),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Barra inferior: Reacciones y acciones
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (!esMiPublicacion) Modifier.clickable { onMeGustaClick() } else Modifier
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = if (leGusta) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Me gusta",
                        tint = if (leGusta) Color(0xFFE53935) else Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${publicacion.meGusta}",
                        fontSize = 12.sp,
                        color = if (leGusta) Color(0xFFE53935) else Color.DarkGray,
                        fontWeight = if (leGusta) FontWeight.Bold else FontWeight.Normal
                    )
                }

                Spacer(modifier = Modifier.width(20.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comentarios",
                        tint = Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${publicacion.comentarios}",
                        fontSize = 12.sp,
                        color = Color.DarkGray
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = "Compartir",
                    tint = Color.Gray,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}