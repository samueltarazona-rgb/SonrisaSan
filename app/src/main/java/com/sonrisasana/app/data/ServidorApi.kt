package com.sonrisasana.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.CookieHandler
import java.net.CookieManager
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

/*
   Propósito: Habla con la API PHP (web/api/index.php), la misma que usan la web y el escritorio.
   Así los tres comparten la base de datos y cualquier cambio se ve en todos lados.
   Usa HttpURLConnection para no meter más librerías.
*/

class ErrorApi(mensaje: String, val codigo: Int = 0, val campos: Map<String, String> = emptyMap()) : Exception(mensaje)

class SesionVencida : Exception("La sesión venció, ingresa de nuevo")

class Snapshot(
    val version: String,
    val pacientes: List<Paciente>,
    val odontologos: List<Odontologo>,
    val citas: List<CitaDetalle>
)

class ServidorApi(urlBase: String) {

    private val endpoint = normalizar(urlBase) + "/api/index.php"

    init {
        // la cookie de sesión de PHP se guarda sola con esto
        if (CookieHandler.getDefault() == null) CookieHandler.setDefault(CookieManager())
    }

    companion object {
        fun normalizar(texto: String): String {
            var u = texto.trim()
            if (u.isEmpty()) throw ErrorApi("Escribe la dirección del servidor")
            if (!u.startsWith("http://") && !u.startsWith("https://")) {
                // XAMPP en la red local (IP, localhost o el emulador) usa http; un dominio, https
                val host = u.substringBefore("/").substringBefore(":")
                val esLocal = host == "localhost" || host.matches(Regex("""\d{1,3}(\.\d{1,3}){3}"""))
                u = (if (esLocal) "http://" else "https://") + u
            }
            u = u.substringBefore("?").trimEnd('/')
            for (cola in listOf("/api/index.php", "/index.php")) {
                if (u.endsWith(cola)) u = u.removeSuffix(cola).trimEnd('/')
            }
            if (u.substringAfter("://").isBlank()) throw ErrorApi("La dirección no es válida")
            return u
        }
    }

    private fun llamar(accion: String, metodo: String = "GET", cuerpo: JSONObject? = null, extra: String = ""): JSONObject {
        val con = URL("$endpoint?r=$accion$extra").openConnection() as HttpURLConnection
        try {
            con.requestMethod = metodo
            con.connectTimeout = 10_000
            con.readTimeout = 15_000
            con.setRequestProperty("X-Cliente", "sonrisa-sana")
            con.setRequestProperty("Accept", "application/json")
            if (cuerpo != null) {
                con.doOutput = true
                con.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                con.outputStream.use { it.write(cuerpo.toString().toByteArray(Charsets.UTF_8)) }
            }
            val codigo = con.responseCode
            val flujo = if (codigo >= 400) con.errorStream else con.inputStream
            val texto = flujo?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""

            val json = try {
                JSONObject(texto)
            } catch (e: Exception) {
                throw ErrorApi("El servidor respondió algo inesperado. ¿La dirección es la correcta?", codigo)
            }

            if (codigo == 401 && accion != "login") throw SesionVencida()

            if (!json.optBoolean("ok", false)) {
                val campos = mutableMapOf<String, String>()
                json.optJSONObject("campos")?.let { c ->
                    c.keys().forEach { k -> campos[k] = c.optString(k) }
                }
                throw ErrorApi(json.optString("error", "Error desconocido"), codigo, campos)
            }
            return json
        } catch (e: SocketTimeoutException) {
            throw ErrorApi("El servidor tardó demasiado en responder")
        } catch (e: IOException) {
            throw ErrorApi("No se pudo conectar con el servidor. Revisa la dirección y tu internet")
        } finally {
            con.disconnect()
        }
    }

    /* ---------- sesión ---------- */

    fun login(usuario: String, password: String): String {
        val r = llamar("login", "POST", JSONObject().put("usuario", usuario).put("password", password))
        return r.optString("nombre", usuario)
    }

    fun logout() {
        try { llamar("logout", "POST", JSONObject()) } catch (e: Exception) { /* da igual si ya venció */ }
    }

    /* ---------- datos ---------- */

    /** Devuelve null si la versión no cambió (nada nuevo en el servidor). */
    fun snapshot(version: String?): Snapshot? {
        val extra = if (version.isNullOrEmpty()) "" else "&v=$version"
        val r = llamar("snapshot", "GET", null, extra)
        if (!r.optBoolean("changed", true)) return null
        return Snapshot(
            version = r.optString("version"),
            pacientes = r.getJSONArray("pacientes").mapear { pacienteDe(it) },
            odontologos = r.getJSONArray("odontologos").mapear { odontologoDe(it) },
            citas = r.getJSONArray("citas").mapear { citaDe(it) }
        )
    }

    fun guardarPaciente(p: Paciente) { llamar("paciente_guardar", "POST", p.aJson()) }
    fun eliminarPaciente(id: Int) { llamar("paciente_eliminar", "POST", JSONObject().put("id", id)) }

    fun guardarOdontologo(o: Odontologo) { llamar("odontologo_guardar", "POST", o.aJson()) }
    fun eliminarOdontologo(id: Int) { llamar("odontologo_eliminar", "POST", JSONObject().put("id", id)) }

    fun guardarCita(c: Cita) { llamar("cita_guardar", "POST", c.aJson()) }
}

/* ---------- conversiones JSON ---------- */

private fun <T> JSONArray.mapear(f: (JSONObject) -> T): List<T> =
    (0 until length()).map { f(getJSONObject(it)) }

// optString devuelve "null" cuando el valor es null, por eso este ayudante
private fun JSONObject.texto(clave: String): String? =
    if (isNull(clave)) null else getString(clave)

private fun pacienteDe(o: JSONObject) = Paciente(
    id = o.getInt("id"),
    nombreCompleto = o.getString("nombre_completo"),
    tipoDocumento = o.getString("tipo_documento"),
    numeroDocumento = o.getString("numero_documento"),
    direccion = o.texto("direccion"),
    telefono = o.texto("telefono"),
    celular = o.texto("celular"),
    fechaNacimiento = o.texto("fecha_nacimiento"),
    edad = if (o.isNull("edad")) null else o.getInt("edad"),
    eps = o.texto("eps"),
    contactoAdicional = o.texto("contacto_adicional"),
    parentesco = o.texto("parentesco")
)

private fun odontologoDe(o: JSONObject) = Odontologo(
    id = o.getInt("id"),
    nombreCompleto = o.getString("nombre_completo"),
    numeroDocumento = o.getString("numero_documento"),
    especialidad = o.texto("especialidad"),
    telefono = o.texto("telefono"),
    celular = o.texto("celular"),
    correo = o.texto("correo"),
    estado = o.optString("estado", "activo")
)

private fun citaDe(o: JSONObject) = CitaDetalle(
    cita = Cita(
        id = o.getInt("id"),
        pacienteId = o.getInt("paciente_id"),
        odontologoId = o.getInt("odontologo_id"),
        fecha = o.getString("fecha"),
        hora = o.getString("hora").take(5),
        motivo = o.texto("motivo"),
        estado = o.optString("estado", "programada")
    ),
    paciente = o.texto("paciente"),
    odontologo = o.texto("odontologo")
)

private fun Paciente.aJson() = JSONObject().apply {
    if (id > 0) put("id", id)
    put("nombre_completo", nombreCompleto)
    put("tipo_documento", tipoDocumento)
    put("numero_documento", numeroDocumento)
    put("direccion", direccion.orEmpty())
    put("telefono", telefono.orEmpty())
    put("celular", celular.orEmpty())
    put("fecha_nacimiento", fechaNacimiento.orEmpty())
    put("eps", eps.orEmpty())
    put("contacto_adicional", contactoAdicional.orEmpty())
    put("parentesco", parentesco.orEmpty())
}

private fun Odontologo.aJson() = JSONObject().apply {
    if (id > 0) put("id", id)
    put("nombre_completo", nombreCompleto)
    put("numero_documento", numeroDocumento)
    put("especialidad", especialidad.orEmpty())
    put("telefono", telefono.orEmpty())
    put("celular", celular.orEmpty())
    put("correo", correo.orEmpty())
    put("estado", estado)
}

private fun Cita.aJson() = JSONObject().apply {
    if (id > 0) put("id", id)
    put("paciente_id", pacienteId)
    put("odontologo_id", odontologoId)
    put("fecha", fecha)
    put("hora", hora)
    put("motivo", motivo.orEmpty())
    put("estado", estado)
}
