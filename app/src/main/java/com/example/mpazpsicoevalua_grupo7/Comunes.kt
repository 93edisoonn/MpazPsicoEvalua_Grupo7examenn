package com.example.mpazpsicoevalua_grupo7

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Pantalla(titulo: String, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(topBar = {
        TopAppBar(title = { Text(titulo) }, navigationIcon = {
            if (onBack != null) TextButton(onClick = onBack) { Text("‹ Volver") }
        })
    }) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content
        )
    }
}

@Composable
fun Tarjeta(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = content) }
}

@Composable
fun Aviso(texto: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Text(texto, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun Barra(fraccion: Float) {
    Box(Modifier.fillMaxWidth().height(10.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(Modifier.fillMaxWidth(fraccion.coerceIn(0.02f, 1f)).height(10.dp).background(MaterialTheme.colorScheme.primary))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Desplegable(etiqueta: String, opciones: List<String>, seleccion: String, onSel: (Int) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = !abierto }) {
        OutlinedTextField(
            value = seleccion, onValueChange = {}, readOnly = true, label = { Text(etiqueta) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEachIndexed { i, o -> DropdownMenuItem(text = { Text(o) }, onClick = { onSel(i); abierto = false }) }
        }
    }
}

@Composable
fun LoginScreen(vm: MainViewModel, onPsico: () -> Unit, onRegistro: () -> Unit, onEstudiante: () -> Unit) {
    var correo by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var ver by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    Pantalla("MPAZ PsicoEvalúa") {
        Text("Escuela Escritora Marcela Paz", style = MaterialTheme.typography.titleMedium)
        Aviso("Herramienta de apoyo para aplicación supervisada. No diagnostica ni reemplaza el criterio del psicólogo PIE. Todos los datos son ficticios.")
        OutlinedTextField(correo, { correo = it }, label = { Text("Correo profesional") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            clave, { clave = it }, label = { Text("Contraseña") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (ver) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { TextButton(onClick = { ver = !ver }) { Text(if (ver) "Ocultar" else "Mostrar") } }
        )
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        Button(onClick = { error = ""; vm.login(correo, clave) { e -> if (e == null) onPsico() else error = e } }, Modifier.fillMaxWidth()) { Text("Ingresar como psicólogo PIE") }
        OutlinedButton(onClick = onRegistro, Modifier.fillMaxWidth()) { Text("Registrar cuenta profesional") }
        HorizontalDivider()
        Button(onClick = onEstudiante, Modifier.fillMaxWidth()) { Text("Ingresar como alumno (código temporal)") }
        Text("Demo psicólogo: psicologo@mpaz.cl / 1234 · Código alumno demo: 205868", style = MaterialTheme.typography.bodySmall)
        Text("Servidor: ${Api.BASE}", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun RegistroScreen(vm: MainViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var clave2 by remember { mutableStateOf("") }
    var ver by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    Pantalla("Registro profesional", onBack) {
        OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre (ficticio)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(correo, { correo = it }, label = { Text("Correo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            clave, { clave = it }, label = { Text("Contraseña") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (ver) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { TextButton(onClick = { ver = !ver }) { Text(if (ver) "Ocultar" else "Mostrar") } }
        )
        OutlinedTextField(
            clave2, { clave2 = it }, label = { Text("Repetir contraseña") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (ver) VisualTransformation.None else PasswordVisualTransformation()
        )
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            when {
                nombre.isBlank() || correo.isBlank() || clave.isBlank() -> error = "Completa todos los campos"
                !correo.trim().matches(Regex("(?i)^[a-z0-9._%+-]+@mpaz\\.cl$")) -> error = "Usa tu correo profesional @mpaz.cl"
                clave != clave2 -> error = "Las contraseñas no coinciden"
                else -> vm.registrar(nombre, correo, clave) { e ->
                    if (e == null) { Toast.makeText(ctx, "Cuenta creada", Toast.LENGTH_SHORT).show(); onBack() } else error = e
                }
            }
        }, Modifier.fillMaxWidth()) { Text("Crear cuenta") }
    }
}
