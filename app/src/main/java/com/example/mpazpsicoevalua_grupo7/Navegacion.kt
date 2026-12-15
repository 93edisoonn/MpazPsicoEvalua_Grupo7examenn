package com.example.mpazpsicoevalua_grupo7

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

/** Guardia de navegación: solo deja ver la pantalla si la sesión tiene el rol requerido; si no, vuelve al login. */
@Composable
fun Guardia(vm: MainViewModel, rol: String, denegar: () -> Unit, contenido: @Composable () -> Unit) {
    if (vm.rol == rol) {
        contenido()
    } else {
        LaunchedEffect(Unit) { denegar() }
    }
}

@Composable
fun AppNav(vm: MainViewModel = viewModel()) {
    val nav = rememberNavController()
    val aLogin: () -> Unit = { nav.navigate("login") { popUpTo(nav.graph.id) { inclusive = true } } }
    val cerrar: () -> Unit = { vm.cerrarSesion(); aLogin() }
    val volver: () -> Unit = { nav.popBackStack(); Unit }
    val intArg = listOf(navArgument("id") { type = NavType.IntType })

    NavHost(nav, startDestination = "login") {
        composable("login") {
            LoginScreen(vm, { nav.navigate("psico") { popUpTo("login") { inclusive = true } } },
                { nav.navigate("registro") }, { nav.navigate("est_codigo") })
        }
        composable("registro") { RegistroScreen(vm, volver) }

        // ----- rutas protegidas del psicólogo -----
        composable("psico") { Guardia(vm, "PSICOLOGO", aLogin) { PsicoHomeScreen(vm, { nav.navigate(it) }, cerrar) } }
        composable("materiales") { Guardia(vm, "PSICOLOGO", aLogin) { MaterialesScreen(vm, { nav.navigate("material/$it") }, volver) } }
        composable("material/{id}", arguments = intArg) {
            Guardia(vm, "PSICOLOGO", aLogin) { MaterialEditScreen(vm, it.arguments?.getInt("id") ?: 0, volver) }
        }
        composable("asignar") { Guardia(vm, "PSICOLOGO", aLogin) { AsignarScreen(vm, volver) } }
        composable("aplicaciones") { Guardia(vm, "PSICOLOGO", aLogin) { AplicacionesScreen(vm, { nav.navigate("detalle/$it") }, volver) } }
        composable("resultados") { Guardia(vm, "PSICOLOGO", aLogin) { ResultadosScreen(vm, { nav.navigate("detalle/$it") }, volver) } }
        composable("historial") { Guardia(vm, "PSICOLOGO", aLogin) { HistorialScreen(vm, volver) } }
        composable("trazabilidad") { Guardia(vm, "PSICOLOGO", aLogin) { TrazabilidadScreen(vm, volver) } }
        composable("detalle/{id}", arguments = intArg) {
            Guardia(vm, "PSICOLOGO", aLogin) { DetalleScreen(vm, it.arguments?.getInt("id") ?: 0, volver) }
        }

        // ----- flujo del alumno -----
        composable("est_codigo") { EstCodigoScreen(vm, { nav.navigate("est_home") { popUpTo("est_codigo") { inclusive = true } } }, volver) }
        composable("est_home") { Guardia(vm, "ALUMNO", aLogin) { EstHomeScreen(vm, { nav.navigate("est_preg") }, cerrar) } }
        composable("est_preg") {
            Guardia(vm, "ALUMNO", aLogin) { EstPreguntasScreen(vm) { nav.navigate("est_fin") { popUpTo("est_home") { inclusive = true } } } }
        }
        composable("est_fin") { Guardia(vm, "ALUMNO", aLogin) { EstFinScreen(cerrar) } }
    }
}
