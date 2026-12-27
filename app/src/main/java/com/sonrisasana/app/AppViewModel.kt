package com.sonrisasana.app

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sonrisasana.app.data.Cita
import com.sonrisasana.app.data.CitaDetalle
import com.sonrisasana.app.data.ErrorApi
import com.sonrisasana.app.data.Odontologo
import com.sonrisasana.app.data.Paciente
import com.sonrisasana.app.data.SesionVencida
import com.sonrisasana.app.data.ServidorApi
import com.sonrisasana.app.data.Snapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
   Propósito: Reemplaza los controladores de PHP.
   Ahora los datos salen del servidor (la misma base de la web) y se revisan cada 5 segundos,
   así lo que se cambie en la web o en el escritorio aparece aquí solo.
*/
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("sesion", Context.MODE_PRIVATE)
    private var api: ServidorApi? = null
    private var version: String? = null
    private var sondeo: Job? = null

    /* ================= SESIÓN ================= */

    // la sesión vive en el servidor (cookie); si se cierra la app se vuelve a pedir el login
    var usuarioNombre by mutableStateOf<String?>(null)
        private set

    val haySesion: Boolean get() = usuarioNombre != null

    /** Última dirección usada, para no escribirla cada vez. */
    val urlGuardada: String get() = prefs.getString("url", "") ?: ""

    /** Mensaje para mostrar en la parte inferior (éxito o error). */
    var mensaje by mutableStateOf<String?>(null)

    /** Devuelve null si entró bien, o el texto del error. */
    suspend fun login(url: String, usuario: String, password: String): String? {
        return try {
            val nuevo = ServidorApi(url)
            val (nombre, datos) = withContext(Dispatchers.IO) {
                val n = nuevo.login(usuario.trim(), password)
                n to nuevo.snapshot(null)
            }
            api = nuevo
            prefs.edit().putString("url", url.trim()).apply()
            usuarioNombre = nombre
            datos?.let { aplicar(it) }
            iniciarSondeo()
            null
        } catch (e: ErrorApi) {
            e.message ?: "No se pudo ingresar"
        } catch (e: Exception) {
            "No se pudo ingresar. Revisa la dirección y tu internet"
        }
    }

    fun logout() {
        val a = api
        viewModelScope.launch(Dispatchers.IO) { a?.logout() }
        cerrarLocal(null)
    }

    private fun cerrarLocal(aviso: String?) {
        sondeo?.cancel()
        api = null
        version = null
        _pacientes.value = emptyList()
        _odontologos.value = emptyList()
        _citas.value = emptyList()
        usuarioNombre = null
        if (aviso != null) mensaje = aviso
    }

    /* ================= SINCRONIZACIÓN ================= */

    private val _pacientes = MutableStateFlow<List<Paciente>>(emptyList())
    private val _odontologos = MutableStateFlow<List<Odontologo>>(emptyList())
    private val _citas = MutableStateFlow<List<CitaDetalle>>(emptyList())

    private fun aplicar(s: Snapshot) {
        version = s.version
        _pacientes.value = s.pacientes
        _odontologos.value = s.odontologos
        _citas.value = s.citas
    }

    private fun iniciarSondeo() {
        sondeo?.cancel()
        sondeo = viewModelScope.launch {
            while (isActive) {
                delay(5_000)
                refrescar()
            }
        }
    }

    private suspend fun refrescar() {
        val a = api ?: return
        try {
            val s = withContext(Dispatchers.IO) { a.snapshot(version) }
            if (s != null) aplicar(s)
        } catch (e: SesionVencida) {
            cerrarLocal("La sesión venció, ingresa de nuevo")
        } catch (e: Exception) {
            // sin conexión por un momento: no se avisa, se reintenta en 5 segundos
        }
    }

    // ejecuta un cambio en el servidor y luego recarga todo
    private fun operar(exito: String, bloque: (ServidorApi) -> Unit) = viewModelScope.launch {
        val a = api ?: return@launch
        try {
            withContext(Dispatchers.IO) { bloque(a) }
            mensaje = exito
            version = null // fuerza traer los datos nuevos
            refrescar()
        } catch (e: SesionVencida) {
            cerrarLocal("La sesión venció, ingresa de nuevo")
        } catch (e: ErrorApi) {
            mensaje = textoError(e)
        } catch (e: Exception) {
            mensaje = "No se pudo conectar con el servidor"
        }
    }

    private fun textoError(e: ErrorApi): String {
        val detalle = e.campos.values.filter { it.isNotBlank() }.joinToString(" · ")
        val base = e.message ?: "Error desconocido"
        return if (detalle.isEmpty()) base else "$base: $detalle"
    }

    /* ================= PACIENTES ================= */

    val pacientes: StateFlow<List<Paciente>> = _pacientes

    suspend fun paciente(id: Int): Paciente? = _pacientes.value.firstOrNull { it.id == id }

    fun guardarPaciente(p: Paciente) = operar(
        if (p.id == 0) "Paciente registrado correctamente" else "Paciente actualizado correctamente"
    ) { it.guardarPaciente(p) }

    fun eliminarPaciente(p: Paciente) = operar("Paciente eliminado") { it.eliminarPaciente(p.id) }

    /* ================= ODONTÓLOGOS ================= */

    val odontologos: StateFlow<List<Odontologo>> = _odontologos

    val odontologosActivos: StateFlow<List<Odontologo>> = _odontologos
        .map { lista -> lista.filter { it.estado == "activo" } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    suspend fun odontologo(id: Int): Odontologo? = _odontologos.value.firstOrNull { it.id == id }

    fun guardarOdontologo(o: Odontologo) = operar(
        if (o.id == 0) "Odontólogo registrado correctamente" else "Odontólogo actualizado correctamente"
    ) { it.guardarOdontologo(o) }

    fun eliminarOdontologo(o: Odontologo) = operar("Odontólogo eliminado") { it.eliminarOdontologo(o.id) }

    /* ================= CITAS ================= */

    fun citas(pacienteId: Int = 0, odontologoId: Int = 0): Flow<List<CitaDetalle>> =
        _citas.map { lista ->
            lista.filter {
                (pacienteId == 0 || it.cita.pacienteId == pacienteId) &&
                    (odontologoId == 0 || it.cita.odontologoId == odontologoId)
            }
        }

    suspend fun cita(id: Int): Cita? = _citas.value.firstOrNull { it.cita.id == id }?.cita

    fun guardarCita(c: Cita) = operar(
        if (c.id == 0) "Cita agendada correctamente" else "Cita actualizada correctamente"
    ) { it.guardarCita(c) }

    // el servidor no borra citas: cancelar es pasarla al estado "cancelada"
    fun eliminarCita(c: Cita) = operar("Cita cancelada") { it.guardarCita(c.copy(estado = "cancelada")) }
}
