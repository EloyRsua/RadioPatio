package com.example.radiopatio.comunidad.model

/**
 * Datos devueltos cuando se crea una nueva comunidad desde el flujo de registro o desde Vecinos.
 */
data class NuevaComunidadFormulario(
    val nombre: String,
    val direccion: String,
    val ciudad: String,
    val codigoPostal: String,
    val tipo: String,
    val numeroPisos: Int = 0,
    val descripcion: String
)
