package com.example.radiopatio.publicacion.model

data class Publicacion(
    val autor: String,
    val inicial: String,
    val fechaCreacion: Long = 0L,
    val contenido: String,
    val meGusta: Int,
    val comentarios: Int
) {
    fun formatearTiempo(ahoraMillis: Long): String {
        if (fechaCreacion <= 0L) return ""

        val diferenciaMs = (ahoraMillis - fechaCreacion).coerceAtLeast(0L)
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
}