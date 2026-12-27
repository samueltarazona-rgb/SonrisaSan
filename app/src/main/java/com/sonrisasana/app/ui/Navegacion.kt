package com.sonrisasana.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sonrisasana.app.AppViewModel

/*
   Propósito: Reemplaza index.php (el enrutador de acciones).
*/
object Rutas {
    const val LOGIN = "login"
    const val PACIENTES = "pacientes"
    const val PACIENTE_FORM = "paciente_form/{id}"
    const val ODONTOLOGOS = "odontologos"
    const val ODONTOLOGO_FORM = "odontologo_form/{id}"
    const val CITAS = "citas?pacienteId={pacienteId}&odontologoId={odontologoId}"
    const val CITA_FORM = "cita_form/{id}"

    fun pacienteForm(id: Int) = "paciente_form/$id"
    fun odontologoForm(id: Int) = "odontologo_form/$id"
    fun citaForm(id: Int) = "cita_form/$id"
    fun citas(pacienteId: Int = 0, odontologoId: Int = 0) =
        "citas?pacienteId=$pacienteId&odontologoId=$odontologoId"
}

private data class Pestana(val ruta: String, val destino: String, val texto: String, val icono: ImageVector)

private val pestanas = listOf(
    Pestana(Rutas.PACIENTES, Rutas.PACIENTES, "Pacientes", Icons.Filled.Person),
    Pestana(Rutas.ODONTOLOGOS, Rutas.ODONTOLOGOS, "Odontólogos", Icons.Filled.Face),
    Pestana(Rutas.CITAS, Rutas.citas(), "Citas", Icons.Filled.DateRange)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavegacion() {
    val vm: AppViewModel = viewModel()
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val entrada by nav.currentBackStackEntryAsState()
    val ruta = entrada?.destination?.route

    val inicio = remember { if (vm.haySesion) Rutas.PACIENTES else Rutas.LOGIN }
    val esLista = ruta in pestanas.map { it.ruta }
    val esFormulario = ruta in listOf(Rutas.PACIENTE_FORM, Rutas.ODONTOLOGO_FORM, Rutas.CITA_FORM)
    val idEdicion = entrada?.arguments?.getInt("id") ?: 0

    // si la sesión se cierra (botón o sesión vencida) se vuelve al login
    LaunchedEffect(vm.usuarioNombre, ruta) {
        if (vm.usuarioNombre == null && ruta != null && ruta != Rutas.LOGIN) {
            nav.navigate(Rutas.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } }
        }
    }

    // Mensajes de éxito (equivale a los alert de ?msg=success|edited|deleted)
    LaunchedEffect(vm.mensaje) {
        vm.mensaje?.let {
            snackbar.showSnackbar(it)
            vm.mensaje = null
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (ruta != null && ruta != Rutas.LOGIN) {
                TopAppBar(
                    title = {
                        if (esLista) {
                            Column {
                                Text("Sonrisa Sana")
                                Text("Hola, ${vm.usuarioNombre.orEmpty()}", fontSize = 12.sp)
                            }
                        } else {
                            Text(tituloFormulario(ruta, idEdicion))
                        }
                    },
                    navigationIcon = {
                        if (esFormulario) {
                            IconButton(onClick = { nav.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                            }
                        }
                    },
                    actions = {
                        if (esLista) {
                            IconButton(onClick = { vm.logout() }) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Azul,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
                    )
                )
            }
        },
        bottomBar = {
            if (esLista) {
                NavigationBar {
                    pestanas.forEach { p ->
                        NavigationBarItem(
                            selected = ruta == p.ruta,
                            onClick = { irAPestana(nav, p.destino) },
                            icon = { Icon(p.icono, contentDescription = null) },
                            label = { Text(p.texto) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (esLista) {
                val (texto, destino) = when (ruta) {
                    Rutas.PACIENTES -> "Nuevo Paciente" to Rutas.pacienteForm(0)
                    Rutas.ODONTOLOGOS -> "Nuevo Odontólogo" to Rutas.odontologoForm(0)
                    else -> "Nueva Cita" to Rutas.citaForm(0)
                }
                ExtendedFloatingActionButton(
                    onClick = { nav.navigate(destino) },
                    containerColor = Verde,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(texto) }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = inicio,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
        ) {
            composable(Rutas.LOGIN) {
                LoginScreen(vm) {
                    nav.navigate(Rutas.PACIENTES) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                }
            }

            composable(Rutas.PACIENTES) {
                PacientesScreen(
                    vm,
                    onEditar = { nav.navigate(Rutas.pacienteForm(it)) },
                    onHistorial = { irAPestana(nav, Rutas.citas(pacienteId = it)) }
                )
            }
            composable(Rutas.PACIENTE_FORM, arguments = listOf(navArgument("id") { type = NavType.IntType })) {
                PacienteFormScreen(vm, it.arguments?.getInt("id") ?: 0) { nav.popBackStack() }
            }

            composable(Rutas.ODONTOLOGOS) {
                OdontologosScreen(
                    vm,
                    onEditar = { nav.navigate(Rutas.odontologoForm(it)) },
                    onHistorial = { irAPestana(nav, Rutas.citas(odontologoId = it)) }
                )
            }
            composable(Rutas.ODONTOLOGO_FORM, arguments = listOf(navArgument("id") { type = NavType.IntType })) {
                OdontologoFormScreen(vm, it.arguments?.getInt("id") ?: 0) { nav.popBackStack() }
            }

            composable(
                Rutas.CITAS,
                arguments = listOf(
                    navArgument("pacienteId") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("odontologoId") { type = NavType.IntType; defaultValue = 0 }
                )
            ) {
                CitasScreen(
                    vm,
                    pacienteId = it.arguments?.getInt("pacienteId") ?: 0,
                    odontologoId = it.arguments?.getInt("odontologoId") ?: 0,
                    onEditar = { id -> nav.navigate(Rutas.citaForm(id)) },
                    onQuitarFiltro = { irAPestana(nav, Rutas.citas()) }
                )
            }
            composable(Rutas.CITA_FORM, arguments = listOf(navArgument("id") { type = NavType.IntType })) {
                CitaFormScreen(vm, it.arguments?.getInt("id") ?: 0) { nav.popBackStack() }
            }
        }
    }
}

private fun irAPestana(nav: NavHostController, destino: String) {
    nav.navigate(destino) {
        popUpTo(Rutas.PACIENTES)
        launchSingleTop = true
    }
}

private fun tituloFormulario(ruta: String?, id: Int): String = when (ruta) {
    Rutas.PACIENTE_FORM -> if (id == 0) "Registrar Paciente" else "Editar Paciente"
    Rutas.ODONTOLOGO_FORM -> if (id == 0) "Registrar Odontólogo" else "Editar Odontólogo"
    Rutas.CITA_FORM -> if (id == 0) "Agendar Nueva Cita" else "Editar Cita"
    else -> "Sonrisa Sana"
}
