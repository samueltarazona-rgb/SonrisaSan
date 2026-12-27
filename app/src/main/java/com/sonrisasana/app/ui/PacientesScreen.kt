package com.sonrisasana.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonrisasana.app.AppViewModel
import com.sonrisasana.app.data.Paciente
import java.time.LocalDate
import java.time.Period

/* ================= LISTA (views/read.php) ================= */

@Composable
fun PacientesScreen(
    vm: AppViewModel,
    onEditar: (Int) -> Unit,
    onHistorial: (Int) -> Unit
) {
    val pacientes by vm.pacientes.collectAsStateWithLifecycle()
    var porEliminar by remember { mutableStateOf<Paciente?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Listado de Pacientes", style = MaterialTheme.typography.titleLarge)
        }
        if (pacientes.isEmpty()) {
            item { TextoVacio("No hay pacientes registrados.") }
        }
        items(pacientes, key = { it.id }) { p ->
            TarjetaRegistro {
                Text(p.nombreCompleto, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("Documento: ${p.tipoDocumento} ${p.numeroDocumento}")
                Text("Edad: ${p.edad ?: "-"}   ·   EPS: ${p.eps.orEmpty().ifBlank { "-" }}")
                if (!p.celular.isNullOrBlank()) Text("Celular: ${p.celular}", color = Gris)
                FilaAcciones(
                    Accion("Historial", Celeste) { onHistorial(p.id) },
                    Accion("Editar", Azul) { onEditar(p.id) },
                    Accion("Eliminar", Rojo) { porEliminar = p }
                )
            }
        }
    }

    porEliminar?.let { p ->
        DialogoConfirmar(
            titulo = "¡Advertencia!",
            mensaje = "¿Estás seguro de que deseas eliminar al paciente ${p.nombreCompleto}? Esta acción no se puede deshacer.",
            textoConfirmar = "Sí, eliminar",
            onConfirmar = { vm.eliminarPaciente(p); porEliminar = null },
            onCancelar = { porEliminar = null }
        )
    }
}

/* ================= FORMULARIO (views/create.php y update.php) ================= */

fun calcularEdad(fecha: String): String =
    runCatching { Period.between(LocalDate.parse(fecha), LocalDate.now()).years.toString() }
        .getOrDefault("")

@Composable
fun PacienteFormScreen(vm: AppViewModel, id: Int, onListo: () -> Unit) {
    var cargado by rememberSaveable { mutableStateOf(id == 0) }
    var original by remember { mutableStateOf<Paciente?>(null) }

    var nombre by rememberSaveable { mutableStateOf("") }
    var tipoDoc by rememberSaveable { mutableStateOf("CC") }
    var numeroDoc by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var celular by rememberSaveable { mutableStateOf("") }
    var fechaNac by rememberSaveable { mutableStateOf("") }
    var edad by rememberSaveable { mutableStateOf("") }
    var eps by rememberSaveable { mutableStateOf("") }
    var contacto by rememberSaveable { mutableStateOf("") }
    var parentesco by rememberSaveable { mutableStateOf("") }
    var intentoGuardar by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (id > 0) {
            vm.paciente(id)?.let { p ->
                original = p
                if (!cargado) {
                    nombre = p.nombreCompleto
                    tipoDoc = p.tipoDocumento
                    numeroDoc = p.numeroDocumento
                    direccion = p.direccion.orEmpty()
                    telefono = p.telefono.orEmpty()
                    celular = p.celular.orEmpty()
                    fechaNac = p.fechaNacimiento.orEmpty()
                    edad = p.edad?.toString().orEmpty()
                    eps = p.eps.orEmpty()
                    contacto = p.contactoAdicional.orEmpty()
                    parentesco = p.parentesco.orEmpty()
                    cargado = true
                }
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Datos personales", style = MaterialTheme.typography.titleMedium, color = Azul)
        Campo("Nombre completo", nombre, { nombre = it }, obligatorio = true, error = intentoGuardar && nombre.isBlank())
        CampoSelector(
            "Tipo de documento",
            listOf("CC" to "C.C.", "TI" to "T.I.", "CE" to "C.E.", "PA" to "Pasaporte"),
            tipoDoc, { tipoDoc = it }, obligatorio = true
        )
        Campo("Número de documento", numeroDoc, { numeroDoc = it }, obligatorio = true,
            error = intentoGuardar && numeroDoc.isBlank(), teclado = KeyboardType.Number)
        Campo("Dirección", direccion, { direccion = it })
        Campo("Teléfono", telefono, { telefono = it }, teclado = KeyboardType.Phone)
        Campo("Celular", celular, { celular = it }, teclado = KeyboardType.Phone)
        CampoFecha("Fecha de nacimiento", fechaNac, {
            fechaNac = it
            edad = calcularEdad(it)
        }, obligatorio = true, error = intentoGuardar && fechaNac.isBlank())
        Campo("Edad", edad, {}, soloLectura = true)
        Campo("EPS", eps, { eps = it }, obligatorio = true, error = intentoGuardar && eps.isBlank())

        Spacer(Modifier.height(8.dp))
        Text("Contacto adicional", style = MaterialTheme.typography.titleMedium, color = Azul)
        Campo("Nombre del contacto", contacto, { contacto = it })
        Campo("Parentesco", parentesco, { parentesco = it })

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                intentoGuardar = true
                if (nombre.isBlank() || numeroDoc.isBlank() || fechaNac.isBlank() || eps.isBlank()) return@Button
                val base = original ?: Paciente(nombreCompleto = "", tipoDocumento = "", numeroDocumento = "")
                vm.guardarPaciente(
                    base.copy(
                        nombreCompleto = nombre.trim(),
                        tipoDocumento = tipoDoc,
                        numeroDocumento = numeroDoc.trim(),
                        direccion = direccion.trim(),
                        telefono = telefono.trim(),
                        celular = celular.trim(),
                        fechaNacimiento = fechaNac,
                        edad = edad.toIntOrNull(),
                        eps = eps.trim(),
                        contactoAdicional = contacto.trim(),
                        parentesco = parentesco.trim()
                    )
                )
                onListo()
            },
            colors = ButtonDefaults.buttonColors(containerColor = if (id == 0) Verde else Azul),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (id == 0) "Guardar Paciente" else "Actualizar Paciente") }
    }
}
