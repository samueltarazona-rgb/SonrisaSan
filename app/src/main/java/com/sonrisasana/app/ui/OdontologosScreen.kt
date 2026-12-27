package com.sonrisasana.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonrisasana.app.AppViewModel
import com.sonrisasana.app.data.Odontologo

/* ================= LISTA (views/odontologo_read.php) ================= */

@Composable
fun OdontologosScreen(
    vm: AppViewModel,
    onEditar: (Int) -> Unit,
    onHistorial: (Int) -> Unit
) {
    val odontologos by vm.odontologos.collectAsStateWithLifecycle()
    var porEliminar by remember { mutableStateOf<Odontologo?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Listado de Odontólogos", style = MaterialTheme.typography.titleLarge) }
        if (odontologos.isEmpty()) {
            item { TextoVacio("No hay odontólogos registrados.") }
        }
        items(odontologos, key = { it.id }) { o ->
            TarjetaRegistro {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        o.nombreCompleto,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (o.estado == "activo") Etiqueta("Activo", Verde) else Etiqueta("Inactivo", Gris)
                }
                Text("Documento: ${o.numeroDocumento}")
                Text("Especialidad: ${o.especialidad.orEmpty().ifBlank { "-" }}")
                if (!o.celular.isNullOrBlank()) Text("Celular: ${o.celular}", color = Gris)
                if (!o.correo.isNullOrBlank()) Text(o.correo, color = Gris)
                FilaAcciones(
                    Accion("Historial", Celeste) { onHistorial(o.id) },
                    Accion("Editar", Azul) { onEditar(o.id) },
                    Accion("Eliminar", Rojo) { porEliminar = o }
                )
            }
        }
    }

    porEliminar?.let { o ->
        DialogoConfirmar(
            titulo = "¡Advertencia!",
            mensaje = "¿Estás seguro de que deseas eliminar al odontólogo ${o.nombreCompleto}? Esta acción no se puede deshacer.",
            textoConfirmar = "Sí, eliminar",
            onConfirmar = { vm.eliminarOdontologo(o); porEliminar = null },
            onCancelar = { porEliminar = null }
        )
    }
}

/* ================= FORMULARIO (odontologo_create.php / update.php) ================= */

@Composable
fun OdontologoFormScreen(vm: AppViewModel, id: Int, onListo: () -> Unit) {
    var cargado by rememberSaveable { mutableStateOf(id == 0) }
    var original by remember { mutableStateOf<Odontologo?>(null) }

    var nombre by rememberSaveable { mutableStateOf("") }
    var documento by rememberSaveable { mutableStateOf("") }
    var estado by rememberSaveable { mutableStateOf("activo") }
    var especialidad by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var celular by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var intentoGuardar by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (id > 0) {
            vm.odontologo(id)?.let { o ->
                original = o
                if (!cargado) {
                    nombre = o.nombreCompleto
                    documento = o.numeroDocumento
                    estado = o.estado
                    especialidad = o.especialidad.orEmpty()
                    telefono = o.telefono.orEmpty()
                    celular = o.celular.orEmpty()
                    correo = o.correo.orEmpty()
                    cargado = true
                }
            }
        }
    }

    val correoInvalido = correo.isNotBlank() &&
        !android.util.Patterns.EMAIL_ADDRESS.matcher(correo.trim()).matches()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Campo("Nombre completo", nombre, { nombre = it }, obligatorio = true, error = intentoGuardar && nombre.isBlank())
        Campo("Número de documento", documento, { documento = it }, obligatorio = true,
            error = intentoGuardar && documento.isBlank(), teclado = KeyboardType.Number)
        CampoSelector("Estado", listOf("activo" to "Activo", "inactivo" to "Inactivo"), estado, { estado = it }, obligatorio = true)
        Campo("Especialidad", especialidad, { especialidad = it })
        Campo("Teléfono", telefono, { telefono = it }, teclado = KeyboardType.Phone)
        Campo("Celular", celular, { celular = it }, teclado = KeyboardType.Phone)
        Campo("Correo", correo, { correo = it }, teclado = KeyboardType.Email, error = intentoGuardar && correoInvalido)

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                intentoGuardar = true
                if (nombre.isBlank() || documento.isBlank() || correoInvalido) return@Button
                val base = original ?: Odontologo(nombreCompleto = "", numeroDocumento = "")
                vm.guardarOdontologo(
                    base.copy(
                        nombreCompleto = nombre.trim(),
                        numeroDocumento = documento.trim(),
                        estado = estado,
                        especialidad = especialidad.trim(),
                        telefono = telefono.trim(),
                        celular = celular.trim(),
                        correo = correo.trim()
                    )
                )
                onListo()
            },
            colors = ButtonDefaults.buttonColors(containerColor = if (id == 0) Verde else Azul),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (id == 0) "Guardar Odontólogo" else "Actualizar Odontólogo") }
    }
}
