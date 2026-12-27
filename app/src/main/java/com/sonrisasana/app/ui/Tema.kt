package com.sonrisasana.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colores tomados de Bootstrap, que usaba la versión web
val Azul = Color(0xFF0D6EFD)
val Verde = Color(0xFF198754)
val Rojo = Color(0xFFDC3545)
val Gris = Color(0xFF6C757D)
val Celeste = Color(0xFF0DCAF0)

private val colores = lightColorScheme(
    primary = Azul,
    onPrimary = Color.White,
    secondary = Verde,
    onSecondary = Color.White,
    error = Rojo,
    background = Color(0xFFF8F9FA),
    surface = Color.White
)

@Composable
fun SonrisaSanaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colores, content = content)
}
