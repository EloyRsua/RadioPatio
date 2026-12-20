package com.example.radiopatio.marketplace.ui.crearProducto

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.radiopatio.RadioPatioApplication
import com.example.radiopatio.marketplace.model.CategoriaProducto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Colores oficiales de RadioPatio
private val AzulPrincipal = Color(0xFF133E54)
private val VerdeBoton = Color(0xFF0F8A5F)
private val TextoPrincipal = Color(0xFF0F172A)
private val FondoApp = Color(0xFFF8FAFC)
private val BordeSuave = Color(0xFFE2E8F0)

@Composable
fun CrearProductoScreen(
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as RadioPatioApplication

    val viewModel: CrearProductoViewModel = viewModel(
        factory = CrearProductoViewModelFactory(
            mercadilloRepository = app.mercadilloRepository,
            userRepository = app.userRepository
        )
    )

    val uiState = viewModel.uiState

    LaunchedEffect(uiState.errorMensaje) {
        val error = uiState.errorMensaje
        if (error != null) {
            Toast.makeText(context, error, Toast.LENGTH_LONG).show()
            viewModel.limpiarError()
        }
    }

    CrearProductoContent(
        uiState = uiState,
        onVolver = onVolver,
        onTituloChange = viewModel::onTituloChange,
        onDescripcionChange = viewModel::onDescripcionChange,
        onPrecioChange = viewModel::onPrecioChange,
        onDiasPrestamoChange = viewModel::onDiasPrestamoChange,
        onModoChange = viewModel::onModoChange,
        onCategoriaChange = viewModel::onCategoriaChange,
        onMarcaChange = viewModel::onMarcaChange,
        onColorChange = viewModel::onColorChange,
        onEstadoUsoChange = viewModel::onEstadoUsoChange,
        onAgregarFoto = viewModel::agregarFoto,
        onAgregarFotos = viewModel::agregarFotos,
        onEliminarFoto = viewModel::eliminarFoto,
        onPublicarClick = {
            viewModel.publicarProducto(context = context, onSuccess = onVolver)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrearProductoContent(
    uiState: CrearProductoUiState,
    onVolver: () -> Unit,
    onTituloChange: (String) -> Unit = {},
    onDescripcionChange: (String) -> Unit = {},
    onPrecioChange: (String) -> Unit = {},
    onDiasPrestamoChange: (String) -> Unit = {},
    onModoChange: (Boolean) -> Unit = {},
    onCategoriaChange: (CategoriaProducto) -> Unit = {},
    onMarcaChange: (String) -> Unit = {},
    onColorChange: (String) -> Unit = {},
    onEstadoUsoChange: (String) -> Unit = {},
    onAgregarFoto: (Uri) -> Unit = {},
    onAgregarFotos: (List<Uri>) -> Unit = {},
    onEliminarFoto: (Uri) -> Unit = {},
    onPublicarClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menuCategoriasExpandido by remember { mutableStateOf(false) }

    val maxFotos = CrearProductoViewModel.MAX_FOTOS
    val huecosRestantes = (maxFotos - uiState.fotosUris.size).coerceAtLeast(0)

    // Selector múltiple de galería (hasta MAX_FOTOS) con copia en IO para no bloquear la UI
    val multiGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = maxFotos)
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val copias = withContext(Dispatchers.IO) {
                uris.take(huecosRestantes).map { uri -> copiarUriACache(context, uri) }
            }
            onAgregarFotos(copias)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            scope.launch {
                val uriCache = withContext(Dispatchers.IO) {
                    guardarBitmapEnCache(context, bitmap)
                }
                onAgregarFoto(uriCache)
            }
        }
    }

    val listaEstados = listOf("Nuevo con etiquetas", "Como nuevo", "Buen estado", "Usado")
    val categoriasDisponibles = CategoriaProducto.entries.filter { it != CategoriaProducto.TODOS }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Publicar Artículo", fontWeight = FontWeight.Bold, color = AzulPrincipal) },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Selector de Modo: Venta vs Préstamo
            Text("¿Qué deseas hacer con el artículo?", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextoPrincipal)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { onModoChange(true) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.esParaComprar) AzulPrincipal else Color.White,
                        contentColor = if (uiState.esParaComprar) Color.White else AzulPrincipal
                    ),
                    shape = RoundedCornerShape(10.dp),
                    border = if (!uiState.esParaComprar) BorderStroke(1.dp, BordeSuave) else null
                ) {
                    Text("Poner en Venta")
                }
                Button(
                    onClick = { onModoChange(false) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!uiState.esParaComprar) VerdeBoton else Color.White,
                        contentColor = if (!uiState.esParaComprar) Color.White else VerdeBoton
                    ),
                    shape = RoundedCornerShape(10.dp),
                    border = if (uiState.esParaComprar) BorderStroke(1.dp, BordeSuave) else null
                ) {
                    Text("Ofrecer en Préstamo")
                }
            }

            // 2. Fotos del Producto
            Text("Fotos del producto", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextoPrincipal)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        multiGalleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = huecosRestantes > 0,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulPrincipal)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Galería (${uiState.fotosUris.size}/$maxFotos)")
                }
                OutlinedButton(
                    onClick = { cameraLauncher.launch(null) },
                    enabled = huecosRestantes > 0,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulPrincipal)
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cámara")
                }
            }

            if (uiState.fotosUris.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(uiState.fotosUris) { uriFoto ->
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, BordeSuave, RoundedCornerShape(10.dp))
                        ) {
                            AsyncImage(
                                model = uriFoto,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .clickable { onEliminarFoto(uriFoto) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Eliminar", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            // 3. Título y Descripción
            OutlinedTextField(
                value = uiState.titulo,
                onValueChange = onTituloChange,
                label = { Text("Título del anuncio *") },
                placeholder = { Text("Ej: Taladro percutor Bosch") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = uiState.errorTitulo,
                supportingText = {
                    if (uiState.errorTitulo) {
                        Text("El título es obligatorio", color = Color(0xFFDC2626), fontSize = 12.sp)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AzulPrincipal,
                    errorBorderColor = Color(0xFFDC2626),
                    errorLabelColor = Color(0xFFDC2626),
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                )
            )
            OutlinedTextField(
                value = uiState.descripcion,
                onValueChange = onDescripcionChange,
                label = { Text("Descripción") },
                placeholder = { Text("Indica detalles, accesorios incluidos...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AzulPrincipal,
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                )
            )

            // 4. Precio (si es venta) o Días de préstamo (si es préstamo)
            if (uiState.esParaComprar) {
                OutlinedTextField(
                    value = uiState.precio,
                    onValueChange = onPrecioChange,
                    label = { Text("Precio (€) *") },
                    placeholder = { Text("Ej: 25€") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = uiState.errorPrecio,
                    supportingText = {
                        if (uiState.errorPrecio) {
                            Text("Indica un precio válido", color = Color(0xFFDC2626), fontSize = 12.sp)
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AzulPrincipal,
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White
                    )
                )
            } else {
                OutlinedTextField(
                    value = uiState.diasPrestamo,
                    onValueChange = onDiasPrestamoChange,
                    label = { Text("Duración máxima del préstamo (en días) *") },
                    placeholder = { Text("Ej: 7") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        Text("Indica cuántos días dejas el producto antes de que te lo devuelvan", fontSize = 12.sp, color = TextoPrincipal.copy(alpha = 0.6f))
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AzulPrincipal,
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White
                    )
                )
            }

            // 5. Categoría (Menú desplegable)
            ExposedDropdownMenuBox(
                expanded = menuCategoriasExpandido,
                onExpandedChange = { menuCategoriasExpandido = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = if (uiState.categoriaSeleccionada == CategoriaProducto.TODOS) "Selecciona una categoría *" else uiState.categoriaSeleccionada.nombre,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Categoría *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuCategoriasExpandido) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AzulPrincipal,
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )

                ExposedDropdownMenu(
                    expanded = menuCategoriasExpandido,
                    onDismissRequest = { menuCategoriasExpandido = false },
                    modifier = Modifier.background(Color.White)
                ) {
                    categoriasDisponibles.forEach { categoria ->
                        DropdownMenuItem(
                            text = { Text(categoria.nombre, color = TextoPrincipal) },
                            onClick = {
                                onCategoriaChange(categoria)
                                menuCategoriasExpandido = false
                            }
                        )
                    }
                }
            }

            // 6. Marca y Color
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = uiState.marca,
                    onValueChange = onMarcaChange,
                    label = { Text("Marca") },
                    placeholder = { Text("Ej: Ikea, Apple...") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AzulPrincipal,
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White
                    )
                )
                OutlinedTextField(
                    value = uiState.colorArticulo,
                    onValueChange = onColorChange,
                    label = { Text("Color") },
                    placeholder = { Text("Ej: Azul, Negro...") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AzulPrincipal,
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White
                    )
                )
            }

            // 7. Estado de uso
            Text("Estado del artículo", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextoPrincipal)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listaEstados) { estado ->
                    FilterChip(
                        selected = uiState.estadoUsoSeleccionado == estado,
                        onClick = { onEstadoUsoChange(estado) },
                        label = { Text(estado) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VerdeBoton,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Botón de Publicar
            Button(
                onClick = onPublicarClick,
                enabled = !uiState.publicando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdeBoton),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (uiState.publicando) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Publicar Anuncio", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

// Función auxiliar para convertir el Bitmap de la cámara a Uri
fun guardarBitmapEnCache(context: android.content.Context, bitmap: Bitmap): Uri {
    val archivo = java.io.File(context.cacheDir, "foto_${System.currentTimeMillis()}.jpg")
    archivo.outputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
    }
    return Uri.fromFile(archivo)
}

// Función auxiliar para copiar una imagen de la galería a la caché local de la app
fun copiarUriACache(context: android.content.Context, uri: Uri): Uri {
    return try {
        val archivo = java.io.File(context.cacheDir, "foto_galeria_${System.currentTimeMillis()}_${(0..999).random()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            archivo.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        Uri.fromFile(archivo)
    } catch (e: Exception) {
        uri
    }
}

@Preview(showBackground = true)
@Composable
fun CrearProductoContentPreview() {
    CrearProductoContent(
        uiState = CrearProductoUiState(),
        onVolver = {}
    )
}