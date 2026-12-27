package com.sonrisasana.app.data

/*
   Propósito: Los datos que maneja la app. Ya no son tablas de Room:
   vienen del servidor (api/index.php) y los nombres coinciden con las columnas de MySQL.
*/

data class Paciente(
    val id: Int = 0,
    val nombreCompleto: String,
    val tipoDocumento: String,
    val numeroDocumento: String,
    val direccion: String? = null,
    val telefono: String? = null,
    val celular: String? = null,
    val fechaNacimiento: String? = null, // yyyy-MM-dd
    val edad: Int? = null,               // la calcula el servidor al guardar
    val eps: String? = null,
    val contactoAdicional: String? = null,
    val parentesco: String? = null
)

data class Odontologo(
    val id: Int = 0,
    val nombreCompleto: String,
    val numeroDocumento: String,
    val especialidad: String? = null,
    val telefono: String? = null,
    val celular: String? = null,
    val correo: String? = null,
    val estado: String = "activo"
)

data class Cita(
    val id: Int = 0,
    val pacienteId: Int,
    val odontologoId: Int,
    val fecha: String, // yyyy-MM-dd
    val hora: String,  // HH:mm
    val motivo: String? = null,
    val estado: String = "programada"
)

/** Cita con el nombre del paciente y del odontólogo (el LEFT JOIN de la versión web). */
data class CitaDetalle(
    val cita: Cita,
    val paciente: String?,
    val odontologo: String?
)
