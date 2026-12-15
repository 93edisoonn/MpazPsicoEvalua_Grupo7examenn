package com.example.mpazpsicoevalua_grupo7

val ESCALA = listOf("Nunca", "A veces", "Casi siempre", "Siempre")
val CURSOS = listOf("Pre-Kínder", "Kínder") + (1..8).map { "$it° Básico" }

data class Instrumento(
    val id: Int, val nombre: String, val tipo: String, val descripcion: String, val edad: String,
    val minutos: Int, val estado: String, val instrucciones: String,
    val preguntas: List<String>, val puntua: Boolean
)

data class Alumno(val id: Int, val identificador: String, val curso: String)

data class Aplicacion(
    val id: Int, val instrumentoId: Int, val alumnoId: Int, val estudiante: String, val curso: String,
    val codigo: String, val estado: String, val inicio: String, val fin: String,
    val respuestas: List<Int>, val puntaje: Int?, val observacion: String
)

data class Registro(val fecha: String, val usuario: String, val accion: String)

data class Todo(val instrumentos: List<Instrumento>, val alumnos: List<Alumno>, val aplicaciones: List<Aplicacion>, val registros: List<Registro>)
