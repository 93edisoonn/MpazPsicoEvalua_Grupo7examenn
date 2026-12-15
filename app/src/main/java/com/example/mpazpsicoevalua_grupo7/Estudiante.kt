package com.example.mpazpsicoevalua_grupo7

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight

@Composable
fun EstCodigoScreen(vm: MainViewModel, onOk: () -> Unit, onBack: () -> Unit) {
    var codigo by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }
    Pantalla("Ingreso alumno", onBack) {
        Text("Escribe el código temporal que te entregó el psicólogo.", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(codigo, { codigo = it; error = "" }, label = { Text("Código temporal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        Button(enabled = !cargando && codigo.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
            cargando = true
            vm.ingresarConCodigo(codigo) { e -> cargando = false; if (e == null) onOk() else error = e }
        }) { Text(if (cargando) "Validando..." else "Ingresar") }
        Aviso("Solo podrás responder la evaluación asignada a tu código. No verás puntajes ni resultados.")
    }
}

@Composable
fun EstHomeScreen(vm: MainViewModel, onComenzar: () -> Unit, onSalir: () -> Unit) {
    BackHandler { onSalir() }
    val a = vm.appAlumno
    val ins = vm.instrAlumno
    Pantalla("Perfil del alumno") {
        if (a == null || ins == null) {
            Text("No hay evaluación asignada.")
        } else {
            Tarjeta {
                Text("Alumno: ${a.estudiante}", fontWeight = FontWeight.Bold)
                Text("Curso: ${a.curso}")
            }
            Text(ins.nombre, style = MaterialTheme.typography.titleLarge)
            Text("Tiempo estimado: ${ins.minutos} minutos · ${ins.preguntas.size} preguntas")
            Tarjeta { Text(ins.instrucciones, style = MaterialTheme.typography.bodyLarge) }
            Button(onClick = onComenzar, Modifier.fillMaxWidth()) { Text("Comenzar") }
        }
        OutlinedButton(onClick = onSalir, Modifier.fillMaxWidth()) { Text("Salir") }
    }
}

@Composable
fun EstPreguntasScreen(vm: MainViewModel, onFin: () -> Unit) {
    BackHandler { }   // evita salir a mitad de la aplicación
    val ins = vm.instrAlumno
    var idx by remember { mutableStateOf(0) }
    var sel by remember { mutableStateOf(-1) }
    var enviando by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    val resp = remember { mutableStateListOf<Int>() }
    if (ins == null || ins.preguntas.isEmpty()) {
        Pantalla("Evaluación") { Text("No hay preguntas disponibles.") }
        return
    }
    val total = ins.preguntas.size
    Pantalla("Pregunta ${idx + 1} de $total") {
        LinearProgressIndicator(progress = { (idx + 1f) / total }, modifier = Modifier.fillMaxWidth())
        Text(ins.preguntas[idx], style = MaterialTheme.typography.titleLarge)
        ESCALA.forEachIndexed { i, t ->
            Row(Modifier.fillMaxWidth().clickable { sel = i }, verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = sel == i, onClick = { sel = i })
                Text(t, style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (err.isNotEmpty()) Text(err, color = MaterialTheme.colorScheme.error)
        Button(enabled = sel >= 0 && !enviando, modifier = Modifier.fillMaxWidth(), onClick = {
            err = ""
            resp.add(sel); sel = -1
            if (idx + 1 < total) {
                idx++
            } else {
                enviando = true
                vm.finalizar(resp.toList()) { e ->
                    enviando = false
                    if (e == null) onFin() else { err = e; resp.removeAt(resp.size - 1) }
                }
            }
        }) { Text(if (idx + 1 < total) "Siguiente" else if (enviando) "Enviando..." else "Finalizar y enviar") }
    }
}

@Composable
fun EstFinScreen(onSalir: () -> Unit) {
    BackHandler { onSalir() }
    Pantalla("Aplicación finalizada") {
        Text("¡Gracias!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Tus respuestas fueron enviadas y guardadas correctamente. El psicólogo las revisará.", style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onSalir, Modifier.fillMaxWidth()) { Text("Salir") }
    }
}
