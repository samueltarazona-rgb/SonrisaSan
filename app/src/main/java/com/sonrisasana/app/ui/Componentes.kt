package com.sonrisasana.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Campo de texto con etiqueta; un '*' indica obligatorio. */
@Composable
fun Campo(
    etiqueta: String,
    valor: String,
    onCambio: (String) -> Unit,
    obligatorio: Boolean = false,
    error: Boolean = false,
    teclado: KeyboardType = KeyboardType.Text,
    soloLectura: Boolean = false
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(if (obligatorio) "$etiqueta *" else etiqueta) },
        singleLine = true,
        isError = error,
        readOnly = soloLectura,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        supportingText = if (error) {
            { Text("Este campo es obligatorio") }
        } else null,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Selector desplegable (equivale a <select>). opciones = lista de (valor, texto). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoSelector(
    etiqueta: String,
    opciones: List<Pair<String, String>>,
    seleccionado: String,
    onSeleccion: (String) -> Unit,
    obligatorio: Boolean = false,
    error: Boolean = false
) {
    var abierto by remember { mutableStateOf(false) }
    val texto = opciones.firstOrNull { it.first == seleccionado }?.second ?: ""

    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = texto,
            onValueChange = {},
            readOnly = true,
            label = { Text(if (obligatorio) "$etiqueta *" else etiqueta) },
            placeholder = { Text("Seleccione...") },
            isError = error,
            supportingText = if (error) {
                { Text("Seleccione una opción") }
            } else null,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { (valor, etiquetaOpcion) ->
                DropdownMenuItem(
                    text = { Text(etiquetaOpcion) },
                    onClick = {
                        onSeleccion(valor)
                        abierto = false
                    }
                )
            }
        }
    }
}

/** Campo de solo lectura que abre un diálogo al tocarlo. */
@Composable
private fun CampoConDialogo(
    etiqueta: String,
    valor: String,
    obligatorio: Boolean,
    error: Boolean,
    onAbrir: () -> Unit
) {
    val interaccion = remember { MutableInteractionSource() }
    val abrir by rememberUpdatedState(onAbrir)
    LaunchedEffect(interaccion) {
        interaccion.interactions.collect { if (it is PressInteraction.Release) abrir() }
    }
    OutlinedTextField(
        value = valor,
        onValueChange = {},
        readOnly = true,
        label = { Text(if (obligatorio) "$etiqueta *" else etiqueta) },
        placeholder = { Text("Toque para elegir") },
        isError = error,
        supportingText = if (error) {
            { Text("Este campo es obligatorio") }
        } else null,
        interactionSource = interaccion,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Fecha en formato yyyy-MM-dd (igual que el input type="date"). */
@Composable
fun CampoFecha(
    etiqueta: String,
    valor: String,
    onCambio: (String) -> Unit,
    obligatorio: Boolean = false,
    error: Boolean = false
) {
    val context = LocalContext.current
    CampoConDialogo(etiqueta, valor, obligatorio, error) {
        val inicial = runCatching { LocalDate.parse(valor) }.getOrDefault(LocalDate.now())
        DatePickerDialog(
            context,
            { _, a, m, d -> onCambio(LocalDate.of(a, m + 1, d).toString()) },
            inicial.year, inicial.monthValue - 1, inicial.dayOfMonth
        ).show()
    }
}

/** Hora en formato HH:mm (igual que el input type="time"). */
@Composable
fun CampoHora(
    etiqueta: String,
    valor: String,
    onCambio: (String) -> Unit,
    obligatorio: Boolean = false,
    error: Boolean = false
) {
    val context = LocalContext.current
    CampoConDialogo(etiqueta, valor, obligatorio, error) {
        val inicial = runCatching { LocalTime.parse(valor) }.getOrDefault(LocalTime.of(8, 0))
        TimePickerDialog(
            context,
            { _, h, min -> onCambio(LocalTime.of(h, min).format(DateTimeFormatter.ofPattern("HH:mm"))) },
            inicial.hour, inicial.minute, true
        ).show()
    }
}

/** Tarjeta contenedora para cada registro de las listas. */
@Composable
fun TarjetaRegistro(contenido: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            contenido()
        }
    }
}

/** Un botón de acción de las tarjetas. */
data class Accion(val texto: String, val color: Color, val onClick: () -> Unit)

/** Fila de botones pequeños (Historial / Editar / Eliminar). */
@Composable
fun FilaAcciones(vararg acciones: Accion) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        acciones.forEach { (texto, color, accion) ->
            Button(
                onClick = accion,
                colors = ButtonDefaults.buttonColors(containerColor = color),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) { Text(texto, fontSize = 13.sp, maxLines = 1) }
        }
    }
}

/** Etiqueta de color (equivale al badge de Bootstrap). */
@Composable
fun Etiqueta(texto: String, color: Color) {
    Surface(color = color, shape = RoundedCornerShape(6.dp)) {
        Text(
            texto,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/** Diálogo de confirmación (equivale a las vistas *_delete.php). */
@Composable
fun DialogoConfirmar(
    titulo: String,
    mensaje: String,
    textoConfirmar: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo, color = Rojo) },
        text = { Text(mensaje) },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                colors = ButtonDefaults.buttonColors(containerColor = Rojo)
            ) { Text(textoConfirmar) }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("No, volver") } }
    )
}

@Composable
fun TextoVacio(texto: String) {
    Text(
        texto,
        color = Gris,
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp)
    )
}
