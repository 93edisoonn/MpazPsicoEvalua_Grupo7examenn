package com.example.mpazpsicoevalua_grupo7

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(app: Application) : AndroidViewModel(app) {
    var usuario by mutableStateOf("")
    var rol by mutableStateOf("")            // "", "PSICOLOGO" o "ALUMNO"
    var errorRed by mutableStateOf("")
    var appAlumno by mutableStateOf<Aplicacion?>(null)
    var instrAlumno by mutableStateOf<Instrumento?>(null)

    val instrumentos = mutableStateListOf<Instrumento>()
    val alumnos = mutableStateListOf<Alumno>()
    val aplicaciones = mutableStateListOf<Aplicacion>()
    val registros = mutableStateListOf<Registro>()

    /** Ejecuta la llamada de red en segundo plano y devuelve el resultado al hilo principal. */
    private fun <T> llamar(bloque: () -> T, ok: (T) -> Unit, fallo: (String) -> Unit = { errorRed = it }) {
        viewModelScope.launch {
            val r: Result<T> = withContext(Dispatchers.IO) { runCatching { bloque() } }
            r.fold(
                onSuccess = { ok(it) },
                onFailure = { e -> fallo(if (e is ApiError) (e.message ?: "Error") else "No se pudo conectar con el servidor (${Api.BASE})") }
            )
        }
    }

    fun instrumento(id: Int) = instrumentos.firstOrNull { it.id == id }

    fun cargarTodo() {
        llamar({ Api.todo() }, { t ->
            errorRed = ""
            instrumentos.clear(); instrumentos.addAll(t.instrumentos)
            alumnos.clear(); alumnos.addAll(t.alumnos)
            aplicaciones.clear(); aplicaciones.addAll(t.aplicaciones)
            registros.clear(); registros.addAll(t.registros)
        })
    }

    // ---------- sesión ----------
    fun login(correo: String, clave: String, res: (String?) -> Unit) {
        llamar({ Api.login(correo.trim(), clave) }, { n ->
            usuario = n; rol = "PSICOLOGO"; errorRed = ""
            cargarTodo(); res(null)
        }, { res(it) })
    }

    fun registrar(nombre: String, correo: String, clave: String, res: (String?) -> Unit) {
        llamar({ Api.registro(nombre.trim(), correo.trim(), clave) }, { res(null) }, { res(it) })
    }

    fun cerrarSesion() {
        usuario = ""; rol = ""; errorRed = ""; appAlumno = null; instrAlumno = null
        instrumentos.clear(); alumnos.clear(); aplicaciones.clear(); registros.clear()
    }

    // ---------- alumno ----------
    fun ingresarConCodigo(codigo: String, res: (String?) -> Unit) {
        llamar({ val a = Api.ingresar(codigo.trim()); Pair(a, Api.instrumento(a.instrumentoId)) }, { p ->
            appAlumno = p.first; instrAlumno = p.second
            usuario = "Alumno ${p.first.estudiante}"; rol = "ALUMNO"
            res(null)
        }, { res(it) })
    }

    fun finalizar(respuestas: List<Int>, res: (String?) -> Unit) {
        val id = appAlumno?.id ?: return res("Sin aplicación activa")
        llamar({ Api.responder(id, respuestas) }, { res(null) }, { res(it) })
    }

    // ---------- psicólogo ----------
    fun guardarInstrumento(i: Instrumento, res: (String?) -> Unit) {
        llamar({ Api.guardarInstrumento(i) }, { cargarTodo(); res(null) }, { res(it) })
    }

    fun eliminarInstrumento(id: Int, res: (String?) -> Unit) {
        llamar({ Api.eliminarInstrumento(id) }, { cargarTodo(); res(null) }, { res(it) })
    }

    fun crearAlumno(ident: String, curso: String, res: (String?) -> Unit) {
        llamar({ Api.crearAlumno(ident.trim(), curso) }, { cargarTodo(); res(null) }, { res(it) })
    }

    fun crearAplicacion(instId: Int, alumnoId: Int, res: (Aplicacion?, String?) -> Unit) {
        llamar({ Api.asignar(instId, alumnoId) }, { a -> cargarTodo(); res(a, null) }, { res(null, it) })
    }

    fun guardarObservacion(id: Int, obs: String, revisada: Boolean, res: (String?) -> Unit) {
        llamar({ Api.observacion(id, obs, revisada) }, { cargarTodo(); res(null) }, { res(it) })
    }

    fun registrarConsulta(id: Int) {
        llamar({ Api.aplicacion(id) }, { }, { })
    }
}
