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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonrisasana.app.AppViewModel
import com.sonrisasana.app.data.Cita
import com.sonrisasana.app.data.CitaDetalle

/* ================= LISTA / HISTORIAL (views/cita_read.php) ================= */

@Composable
fun CitasScreen(
    vm: AppViewModel,
    pacienteId: Int,
    odontologoId: Int,
    onEditar: (Int) -> Unit,
    onQuitarFiltro: () -> Unit
) {
    val citas by remember(pacienteId, odontologoId) { vm.citas(pacienteId, odontologoId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val pacientes by vm.pacientes.collectAsStateWithLifecycle()
    val odontologos by vm.odontologos.collectAsStateWithLifecycle()
    var porCancelar by remember { mutableStateOf<CitaDetalle?>(null) }

    val filtro = when {
        pacienteId > 0 -> pacientes.firstOrNull { it.id == pacienteId }?.let { "Historial del paciente: ${it.nombreCompleto}" }
        odontologoId > 0 -> odontologos.firstOrNull { it.id == odontologoId }?.let { "Citas del odontólogo: ${it.nombreCompleto}" }
        else -> null
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Citas Odontológicas", style = MaterialTheme.typography.titleLarge) }
        if (filtro != null) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(filtro, color = Azul, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = onQuitarFiltro) { Text("Ver todas") }
                }
            }
        }
        if (citas.isEmpty()) {
            item { TextoVacio("No hay citas registradas.") }
        }
        items(citas, key = { it.cita.id }) { d ->
            TarjetaRegistro {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${d.cita.fecha}  ·  ${d.cita.hora.take(5)}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    EtiquetaEstado(d.cita.estado)
                }
                Text("Paciente: ${d.paciente ?: "(eliminado)"}")
                Text("Odontólogo: ${d.odontologo ?: "(eliminado)"}")
                if (!d.cita.motivo.isNullOrBlank()) Text("Motivo: ${d.cita.motivo}", color = Gris)
                FilaAcciones(
                    Accion("Editar", Azul) { onEditar(d.cita.id) },
                    Accion("Cancelar", Rojo) { porCancelar = d }
                )
            }
        }
    }

    porCancelar?.let { d ->
        DialogoConfirmar(
            titulo = "¡Advertencia!",
            mensaje = "¿Estás seguro de que deseas cancelar la cita de ${d.paciente ?: "-"} con " +
                "${d.odontologo ?: "-"} el ${d.cita.fecha} a las ${d.cita.hora.take(5)}?",
            textoConfirmar = "Sí, cancelar cita",
            onConfirmar = { vm.eliminarCita(d.cita); porCancelar = null },
            onCancelar = { porCancelar = null }
        )
    }
}

@Composable
fun EtiquetaEstado(estado: String) = when (estado) {
    "programada" -> Etiqueta("Programada", Azul)
    "atendida" -> Etiqueta("Atendida", Verde)
    else -> Etiqueta(estado.replaceFirstChar { it.uppercase() }, Gris)
}

/* ================= FORMULARIO (cita_create.php / cita_update.php) ================= */

@Composable
fun CitaFormScreen(vm: AppViewModel, id: Int, onListo: () -> Unit) {
    val esNueva = id == 0
    val pacientes by vm.pacientes.collectAsStateWithLifecycle()
    // al agendar solo se muestran los activos; al editar, todos (igual que la web)
    val odontologos by (if (esNueva) vm.odontologosActivos else vm.odontologos).collectAsStateWithLifecycle()

    var cargado by rememberSaveable { mutableStateOf(esNueva) }
    var original by remember { mutableStateOf<Cita?>(null) }

    var pacienteId by rememberSaveable { mutableStateOf("") }
    var odontologoId by rememberSaveable { mutableStateOf("") }
    var fecha by rememberSaveable { mutableStateOf("") }
    var hora by rememberSaveable { mutableStateOf("") }
    var motivo by rememberSaveable { mutableStateOf("") }
    var estado by rememberSaveable { mutableStateOf("programada") }
    var intentoGuardar by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (id > 0) {
            vm.cita(id)?.let { c ->
                original = c
                if (!cargado) {
                    pacienteId = c.pacienteId.toString()
                    odontologoId = c.odontologoId.toString()
                    fecha = c.fecha
                    hora = c.hora.take(5)
                    motivo = c.motivo.orEmpty()
                    estado = c.estado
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
        CampoSelector(
            "Paciente",
            pacientes.map { it.id.toString() to "${it.nombreCompleto} (${it.numeroDocumento})" },
            pacienteId, { pacienteId = it },
            obligatorio = true, error = intentoGuardar && pacienteId.isBlank()
        )
        CampoSelector(
            "Odontólogo",
            odontologos.map { it.id.toString() to "${it.nombreCompleto} - ${it.especialidad.orEmpty()}" },
            odontologoId, { odontologoId = it },
            obligatorio = true, error = intentoGuardar && odontologoId.isBlank()
        )
        CampoFecha("Fecha", fecha, { fecha = it }, obligatorio = true, error = intentoGuardar && fecha.isBlank())
        CampoHora("Hora", hora, { hora = it }, obligatorio = true, error = intentoGuardar && hora.isBlank())
        if (!esNueva) {
            CampoSelector(
                "Estado",
                listOf("programada" to "Programada", "atendida" to "Atendida", "cancelada" to "Cancelada"),
                estado, { estado = it }, obligatorio = true
            )
        }
        Campo("Motivo de la consulta", motivo, { motivo = it })

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                intentoGuardar = true
                if (pacienteId.isBlank() || odontologoId.isBlank() || fecha.isBlank() || hora.isBlank()) return@Button
                val base = original ?: Cita(pacienteId = 0, odontologoId = 0, fecha = "", hora = "")
                vm.guardarCita(
                    base.copy(
                        pacienteId = pacienteId.toInt(),
                        odontologoId = odontologoId.toInt(),
                        fecha = fecha,
                        hora = hora,
                        motivo = motivo.trim(),
                        estado = if (esNueva) "programada" else estado
                    )
                )
                onListo()
            },
            colors = ButtonDefaults.buttonColors(containerColor = if (esNueva) Verde else Azul),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (esNueva) "Guardar Cita" else "Actualizar Cita") }
    }
}
