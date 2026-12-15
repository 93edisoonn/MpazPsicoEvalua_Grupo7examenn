package com.example.mpazpsicoevalua_grupo7

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun PsicoHomeScreen(vm: MainViewModel, ir: (String) -> Unit, salir: () -> Unit) {
    Pantalla("Panel psicólogo PIE") {
        Text("Hola, ${vm.usuario}", style = MaterialTheme.typography.titleMedium)
        if (vm.errorRed.isNotEmpty()) {
            Text(vm.errorRed, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = { vm.cargarTodo() }, Modifier.fillMaxWidth()) { Text("Reintentar conexión") }
        }
        Aviso("Solo este perfil puede ver respuestas y puntajes. La interpretación es exclusiva del psicólogo.")
        listOf(
            "materiales" to "Materiales (crear y modificar)",
            "asignar" to "Asignar evaluación y generar código",
            "aplicaciones" to "Supervisar aplicaciones",
            "resultados" to "Resultados y análisis",
            "historial" to "Historial de aplicaciones",
            "trazabilidad" to "Trazabilidad de acciones"
        ).forEach { (ruta, texto) -> Button(onClick = { ir(ruta) }, Modifier.fillMaxWidth()) { Text(texto) } }
        OutlinedButton(onClick = salir, Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
    }
}

// ---------------- MATERIALES (CRUD de instrumentos) ----------------
@Composable
fun MaterialesScreen(vm: MainViewModel, editar: (Int) -> Unit, onBack: () -> Unit) {
    var msg by remember { mutableStateOf("") }
    Pantalla("Materiales", onBack) {
        Button(onClick = { editar(0) }, Modifier.fillMaxWidth()) { Text("+ Nuevo material") }
        if (msg.isNotEmpty()) Text(msg, color = MaterialTheme.colorScheme.error)
        vm.instrumentos.forEach { i ->
            Tarjeta {
                Text(i.nombre, fontWeight = FontWeight.Bold)
                Text("${i.tipo} · ${i.preguntas.size} preguntas · ${i.minutos} min")
                Text("Dirigido a: ${i.edad}")
                Text("Estado: ${i.estado}", color = if (i.estado == "Disponible") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { editar(i.id) }) { Text("Editar") }
                    OutlinedButton(onClick = {
                        vm.eliminarInstrumento(i.id) { e -> msg = e ?: "" }
                    }) { Text("Eliminar") }
                }
            }
        }
    }
}

@Composable
fun MaterialEditScreen(vm: MainViewModel, id: Int, onBack: () -> Unit) {
    val base = vm.instrumento(id)
    val tipos = listOf("Cuestionario educativo", "Prueba psicométrica simulada")
    val estados = listOf("Disponible", "No disponible")
    val niveles = listOf("Pre-Kínder y Kínder", "1° a 4° básico", "1° a 6° básico", "3° a 8° básico", "5° a 8° básico", "Todos los niveles")
    var nombre by remember { mutableStateOf(base?.nombre ?: "") }
    var tipo by remember { mutableStateOf(base?.tipo ?: tipos[0]) }
    var desc by remember { mutableStateOf(base?.descripcion ?: "") }
    var edad by remember { mutableStateOf(base?.edad ?: "Todos los niveles") }
    var minutos by remember { mutableStateOf((base?.minutos ?: 10).toString()) }
    var estado by remember { mutableStateOf(base?.estado ?: estados[0]) }
    var instr by remember { mutableStateOf(base?.instrucciones ?: "") }
    var puntua by remember { mutableStateOf(base?.puntua ?: true) }
    val preguntas = remember { mutableStateListOf<String>().apply { addAll(base?.preguntas?.ifEmpty { listOf("") } ?: listOf("")) } }
    var error by remember { mutableStateOf("") }
    Pantalla(if (id == 0) "Nuevo material" else "Editar material", onBack) {
        OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre del instrumento") }, modifier = Modifier.fillMaxWidth())
        Desplegable("Tipo", tipos, tipo) { tipo = tipos[it] }
        OutlinedTextField(desc, { desc = it }, label = { Text("Descripción y finalidad") }, modifier = Modifier.fillMaxWidth())
        Desplegable("Rango de edad o nivel", niveles, edad) { edad = niveles[it] }
        OutlinedTextField(minutos, { minutos = it.filter { c -> c.isDigit() } }, label = { Text("Tiempo estimado (min)") }, modifier = Modifier.fillMaxWidth())
        Desplegable("Estado", estados, estado) { estado = estados[it] }
        OutlinedTextField(instr, { instr = it }, label = { Text("Instrucciones de aplicación") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = puntua, onCheckedChange = { puntua = it })
            Text("  Puntaje de prueba (solo si la licencia lo permite)")
        }
        Text("Preguntas (escala: ${ESCALA.joinToString(" / ")})", fontWeight = FontWeight.Bold)
        preguntas.forEachIndexed { i, p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(p, { preguntas[i] = it }, label = { Text("Pregunta ${i + 1}") }, modifier = Modifier.weight(1f))
                TextButton(onClick = { if (preguntas.size > 1) preguntas.removeAt(i) }) { Text("Quitar") }
            }
        }
        OutlinedButton(onClick = { preguntas.add("") }, Modifier.fillMaxWidth()) { Text("+ Agregar pregunta") }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            val ps = preguntas.map { it.trim() }.filter { it.isNotEmpty() }
            if (nombre.isBlank() || ps.isEmpty()) {
                error = "Ingresa un nombre y al menos una pregunta"
            } else {
                vm.guardarInstrumento(Instrumento(id, nombre.trim(), tipo, desc.trim(), edad.trim(), minutos.toIntOrNull() ?: 10, estado, instr.trim(), ps, puntua)) { e -> if (e == null) onBack() else error = e }
            }
        }, Modifier.fillMaxWidth()) { Text("Guardar material") }
    }
}

// ---------------- ASIGNAR EVALUACIÓN + CÓDIGO ----------------
@Composable
fun AsignarScreen(vm: MainViewModel, onBack: () -> Unit) {
    val disp = vm.instrumentos.filter { it.estado == "Disponible" && it.preguntas.isNotEmpty() }
    var iSel by remember { mutableStateOf(0) }
    var aSel by remember { mutableStateOf(0) }
    var creada by remember { mutableStateOf<Aplicacion?>(null) }
    var cursoNuevo by remember { mutableStateOf(CURSOS[3]) }
    var msg by remember { mutableStateOf("") }
    // Identificador automático: siguiente número después del mayor EST-XXX que exista
    val max = vm.alumnos.mapNotNull { a ->
        a.identificador.takeIf { it.startsWith("EST-") }?.removePrefix("EST-")?.toIntOrNull()
    }.maxOrNull() ?: 0
    val siguiente = "EST-%03d".format(max + 1)
    Pantalla("Asignar evaluación", onBack) {
        if (disp.isEmpty()) {
            Text("No hay materiales disponibles. Crea o habilita uno en Materiales.")
        } else {
            val ins = disp.getOrElse(iSel) { disp[0] }
            Desplegable("Instrumento", disp.map { it.nombre }, ins.nombre) { iSel = it }
            val al = vm.alumnos.getOrNull(aSel)
            Desplegable("Alumno ficticio", vm.alumnos.map { "${it.identificador} · ${it.curso}" }, al?.let { "${it.identificador} · ${it.curso}" } ?: "") { aSel = it }
            Button(enabled = al != null, onClick = { vm.crearAplicacion(ins.id, al!!.id) { a, e -> creada = a; msg = e ?: "" } }, modifier = Modifier.fillMaxWidth()) {
                Text("Asignar y generar código temporal")
            }
        }
        creada?.let { a ->
            Tarjeta {
                Text("Aplicación #${a.id} asignada a ${a.estudiante}", fontWeight = FontWeight.Bold)
                Text("Código temporal: ${a.codigo}", style = MaterialTheme.typography.headlineMedium)
                Text("Entrega este código al alumno; solo sirve para su evaluación.")
            }
        }
        HorizontalDivider()
        Text("Nuevo alumno ficticio", fontWeight = FontWeight.Bold)
        OutlinedTextField(siguiente, {}, readOnly = true, label = { Text("Identificador automático") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Desplegable("Curso ficticio", CURSOS, cursoNuevo) { cursoNuevo = CURSOS[it] }
        if (msg.isNotEmpty()) Text(msg)
        OutlinedButton(onClick = {
            vm.crearAlumno(siguiente, cursoNuevo) { e -> msg = e ?: "Alumno $siguiente creado" }
        }, Modifier.fillMaxWidth()) { Text("Crear alumno") }
    }
}

// ---------------- SUPERVISIÓN / DETALLE ----------------
@Composable
fun AplicacionesScreen(vm: MainViewModel, ver: (Int) -> Unit, onBack: () -> Unit) {
    LaunchedEffect(Unit) { vm.cargarTodo() }
    Pantalla("Supervisar aplicaciones", onBack) {
        vm.aplicaciones.forEach { a ->
            val ins = vm.instrumento(a.instrumentoId) ?: return@forEach
            Tarjeta {
                Text("#${a.id} · ${ins.nombre}", fontWeight = FontWeight.Bold)
                Text("${a.estudiante} · ${a.curso} · Código: ${a.codigo}")
                Text("Estado: ${a.estado}")
                Button(onClick = { ver(a.id) }) { Text(if (a.estado == "Finalizada" || a.estado == "Revisada") "Revisar respuestas" else "Ver detalle") }
            }
        }
    }
}

@Composable
fun DetalleScreen(vm: MainViewModel, id: Int, onBack: () -> Unit) {
    val a = vm.aplicaciones.firstOrNull { it.id == id }
    LaunchedEffect(id) { vm.registrarConsulta(id) }
    var obs by remember(a?.observacion) { mutableStateOf(a?.observacion ?: "") }
    var guardado by remember { mutableStateOf("") }
    Pantalla("Aplicación #$id", onBack) {
        val ins = a?.let { vm.instrumento(it.instrumentoId) }
        if (a == null || ins == null) {
            Text("Aplicación no encontrada")
        } else {
            Tarjeta {
                Text(ins.nombre, fontWeight = FontWeight.Bold)
                Text("Alumno ficticio: ${a.estudiante} · ${a.curso}")
                Text("Estado: ${a.estado}")
                Text("Inicio: ${a.inicio}")
                Text("Fin: ${a.fin}")
                Text("Responsable: ${vm.usuario}")
            }
            val p = a.puntaje
            if (ins.puntua && p != null) {
                val max = ins.preguntas.size * 3
                Tarjeta {
                    Text("Puntaje de prueba: $p / $max", fontWeight = FontWeight.Bold)
                    Barra(p.toFloat() / max)
                    Text("Resultado de prueba. No es una interpretación profesional ni un diagnóstico.")
                }
            } else {
                Text("Puntaje no disponible (en desarrollo o sin licencia de puntuación).")
            }
            Text("Respuestas y análisis por pregunta", fontWeight = FontWeight.Bold)
            if (a.respuestas.isEmpty()) Text("Aún no hay respuestas.")
            a.respuestas.forEachIndexed { i, r ->
                if (i < ins.preguntas.size) Tarjeta {
                    Text("${i + 1}. ${ins.preguntas[i]}")
                    Text("→ ${ESCALA.getOrElse(r) { "-" }} ($r/3)")
                    Barra(r / 3f)
                }
            }
            OutlinedTextField(obs, { obs = it }, label = { Text("Observación profesional (ficticia)") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            if (guardado.isNotEmpty()) Text(guardado, color = MaterialTheme.colorScheme.primary)
            Button(onClick = { vm.guardarObservacion(id, obs, false) { e -> guardado = e ?: "Observación guardada" } }, Modifier.fillMaxWidth()) { Text("Guardar observación") }
            if (a.estado == "Finalizada") {
                OutlinedButton(onClick = { vm.guardarObservacion(id, obs, true) { e -> guardado = e ?: "Marcada como revisada" } }, Modifier.fillMaxWidth()) { Text("Marcar como revisada") }
            }
        }
    }
}

// ---------------- RESULTADOS Y ANÁLISIS ----------------
@Composable
fun ResultadosScreen(vm: MainViewModel, ver: (Int) -> Unit, onBack: () -> Unit) {
    LaunchedEffect(Unit) { vm.cargarTodo() }
    val fin = vm.aplicaciones.filter { it.estado == "Finalizada" || it.estado == "Revisada" }
    Pantalla("Resultados y análisis", onBack) {
        Aviso("Los puntajes son de prueba y no constituyen diagnóstico. La interpretación es del psicólogo.")
        Tarjeta {
            Text("Resumen general", fontWeight = FontWeight.Bold)
            Text("Aplicaciones completadas: ${fin.size}")
            Text("Pendientes de revisión: ${fin.count { it.estado == "Finalizada" }}")
            val ps = fin.mapNotNull { it.puntaje }
            if (ps.isNotEmpty()) Text("Puntaje promedio de prueba: ${"%.1f".format(ps.average())}")
        }
        if (fin.isEmpty()) Text("Aún no hay resultados.")
        fin.forEach { a ->
            val ins = vm.instrumento(a.instrumentoId) ?: return@forEach
            val p = a.puntaje
            Tarjeta {
                Text("#${a.id} · ${a.estudiante} · ${a.curso}", fontWeight = FontWeight.Bold)
                Text("${ins.nombre} · ${a.estado}")
                if (p != null) {
                    val max = ins.preguntas.size * 3
                    Text("Puntaje de prueba: $p / $max")
                    Barra(p.toFloat() / max)
                }
                Button(onClick = { ver(a.id) }) { Text("Analizar") }
            }
        }
        vm.instrumentos.forEach { ins ->
            val apps = fin.filter { it.instrumentoId == ins.id && it.respuestas.size == ins.preguntas.size }
            if (apps.isNotEmpty()) {
                Tarjeta {
                    Text("Promedio por pregunta: ${ins.nombre} (${apps.size} aplic.)", fontWeight = FontWeight.Bold)
                    ins.preguntas.forEachIndexed { i, texto ->
                        val prom = apps.map { it.respuestas[i] }.average().toFloat()
                        Text("${i + 1}. $texto")
                        Barra(prom / 3f)
                        Text("Promedio ${"%.1f".format(prom)} / 3")
                    }
                }
            }
        }
    }
}

@Composable
fun HistorialScreen(vm: MainViewModel, onBack: () -> Unit) {
    Pantalla("Historial de aplicaciones", onBack) {
        vm.aplicaciones.forEach { a ->
            val ins = vm.instrumento(a.instrumentoId) ?: return@forEach
            Tarjeta {
                Text("#${a.id} · ${ins.nombre}", fontWeight = FontWeight.Bold)
                Text("${a.estudiante} · ${a.curso} · ${a.estado}")
                Text("Inicio: ${a.inicio} · Fin: ${a.fin}")
            }
        }
    }
}

@Composable
fun TrazabilidadScreen(vm: MainViewModel, onBack: () -> Unit) {
    LaunchedEffect(Unit) { vm.cargarTodo() }
    Pantalla("Trazabilidad", onBack) {
        Text("Fecha, hora y usuario responsable de cada acción (guardado en la base de datos).")
        if (vm.registros.isEmpty()) Text("Sin registros aún.")
        vm.registros.forEach { r ->
            Tarjeta { Text(r.accion, fontWeight = FontWeight.Bold); Text("${r.fecha} · ${r.usuario}") }
        }
    }
}
