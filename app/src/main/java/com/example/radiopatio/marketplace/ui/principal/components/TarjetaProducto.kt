package com.example.radiopatio.marketplace.ui.principal.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.radiopatio.marketplace.model.CategoriaProducto
import com.example.radiopatio.marketplace.model.EstadoProducto
import com.example.radiopatio.marketplace.model.Producto
import com.example.radiopatio.ui.theme.AzulPrincipal
import com.example.radiopatio.ui.theme.BordeGris
import com.example.radiopatio.ui.theme.FondoSuaveVerde
import com.example.radiopatio.ui.theme.RadioPatioTheme
import com.example.radiopatio.ui.theme.TextoSecundario
import com.example.radiopatio.ui.theme.VerdePrecio
import com.example.radiopatio.ui.theme.VerdePrincipal
import com.example.radiopatio.ui.theme.VerdeSecundario

/**
 * Componente visual para la tarjeta de un producto en el mercadillo
 */
@Composable
fun TarjetaProducto(
    producto: Producto,
    currentUid: String,
    modifier: Modifier = Modifier,
    esAdmin: Boolean = false,
    onClick: () -> Unit,
    onEliminarClick: () -> Unit = {},
    onFavoritoClick: () -> Unit = {},
) {
    val esMiProducto = currentUid.isNotBlank() && (producto.vendedorUid == currentUid)
    val bloquearMeGusta = esMiProducto || esAdmin
    val esFavorito = producto.esFavoritoDe(currentUid)
    var mostrarDialogoEliminar by remember { mutableStateOf(false) }

    val colorBorde = if (esMiProducto) VerdeSecundario else BordeGris
    val grosorBorde = if (esMiProducto) 1.5.dp else 1.dp
    val colorFondoTarjeta = if (esMiProducto) FondoSuaveVerde else MaterialTheme.colorScheme.surface

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colorFondoTarjeta)
            .border(grosorBorde, colorBorde, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(10.dp)
    ) {
        // Hueco de la imagen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(115.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFF0F4F7)),
            contentAlignment = Alignment.Center
        ) {
            if (!producto.imagenUrl.isNullOrBlank()) {
                AsyncImage(
                    model = producto.imagenUrl,
                    contentDescription = producto.titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.ShoppingBag,
                    contentDescription = null,
                    tint = Color(0xFF90A4AE),
                    modifier = Modifier.size(36.dp)
                )
            }

            // Insignia superior izquierda según estado o autoría
            when {
                producto.estado == EstadoProducto.EN_ENTREGA -> {
                    val esMiCompra = producto.compradorUid.isNotBlank() && producto.compradorUid == currentUid
                    Surface(
                        color = if (esMiCompra) VerdePrincipal else Color(0xD9B45309),
                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = if (esMiCompra) "RESERVADO POR TI" else "RESERVADO",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                producto.estado == EstadoProducto.PRESTADO -> {
                    Surface(
                        color = Color(0xFF1E40AF),
                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "EN PRÉSTAMO",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                producto.estado == EstadoProducto.VENDIDO -> {
                    Surface(
                        color = AzulPrincipal,
                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "COMPRADO",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                producto.estado == EstadoProducto.DEVUELTO -> {
                    Surface(
                        color = Color(0xFF475569),
                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "DEVUELTO",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                esMiProducto -> {
                    Surface(
                        color = AzulPrincipal,
                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "TU ANUNCIO",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Contador y Botón de Favorito en la esquina superior derecha
            val totalLikes = producto.likes.size

            if (bloquearMeGusta) {
                if (totalLikes > 0) {
                    Surface(
                        color = Color.White.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFE53935),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "$totalLikes",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AzulPrincipal
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.9f))
                        .clickable { onFavoritoClick() }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (esFavorito) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (esFavorito) "Quitar de favoritos" else "Añadir a favoritos",
                            tint = if (esFavorito) Color(0xFFE53935) else Color.Gray,
                            modifier = Modifier.size(15.dp)
                        )
                        if (totalLikes > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$totalLikes",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (esFavorito) Color(0xFFE53935) else Color.DarkGray
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Fila con Título y Papelera (solo si es tuyo y está disponible)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = producto.titulo.trim(),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                softWrap = true,
                color = AzulPrincipal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (esAdmin || (esMiProducto && producto.estado == EstadoProducto.DISPONIBLE)) {
                IconButton(
                    onClick = { mostrarDialogoEliminar = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Eliminar artículo",
                        tint = Color(0xFFB91C1C),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Precio en verde
        Text(
            text = producto.precio.trim(),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            softWrap = true,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = VerdePrecio,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(2.dp))

        // Ubicación y antigüedad
        Text(
            text = if (esMiProducto) "Tu artículo · ${producto.ubicacionYTiempo}" else producto.ubicacionYTiempo,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            softWrap = true,
            color = if (esMiProducto) VerdePrincipal else Color.Gray,
            fontWeight = if (esMiProducto) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (mostrarDialogoEliminar) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoEliminar = false },
            title = {
                Text(
                    text = "Eliminar artículo",
                    fontWeight = FontWeight.Bold,
                    color = AzulPrincipal
                )
            },
            text = {
                Text(
                    if (esAdmin && !esMiProducto) {
                        "¿Seguro que quieres eliminar el anuncio \"${producto.titulo}\" como administrador por considerarlo inadecuado? Esta acción no se puede deshacer."
                    } else {
                        "¿Seguro que quieres eliminar \"${producto.titulo}\"? Esta acción no se puede deshacer."
                    },
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarDialogoEliminar = false
                        onEliminarClick()
                    }
                ) {
                    Text(
                        text = "Eliminar",
                        color = Color(0xFFB91C1C),
                        fontWeight = FontWeight.Bold
                    )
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

@Preview(showBackground = true)
@Composable
fun TarjetaProductoPreview() {
    RadioPatioTheme {
        TarjetaProducto(
            producto = Producto(
                id = "1",
                titulo = "Mesa auxiliar",
                precio = "15€",
                ubicacion = "1ºA",
                fechaCreacion = System.currentTimeMillis() - 3600_000L,
                categoriaProducto = CategoriaProducto.MUEBLES,
                esParaComprar = true
            ),
            currentUid = "",
            onClick = {},
            modifier = Modifier
                .padding(16.dp)
                .width(180.dp)
        )
    }
}