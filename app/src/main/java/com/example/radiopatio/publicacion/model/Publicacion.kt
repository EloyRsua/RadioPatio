package com.example.radiopatio.publicacion.model

data class Publicacion(
    val autor: String,
    val inicial: String,
    val tiempoYUbica: String,
    val contenido: String,
    val meGusta: Int,
    val comentarios: Int
)