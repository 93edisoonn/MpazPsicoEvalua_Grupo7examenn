package com.example.mpazpsicoevalua_grupo7

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class ApiError(mensaje: String) : Exception(mensaje)

/** Cliente REST del microservicio Spring Boot (que a su vez usa MySQL). */
object Api {
    // Emulador Android -> tu PC = 10.0.2.2. Con celular real usa la IP de tu PC, ej: "http://192.168.1.50:8080/api"
    const val BASE = "http://10.0.2.2:8080/api"

    private fun llamar(metodo: String, ruta: String, cuerpo: JSONObject? = null): String {
        val con = URL(BASE + ruta).openConnection() as HttpURLConnection
        try {
            con.requestMethod = metodo
            con.connectTimeout = 5000
            con.readTimeout = 10000
            con.setRequestProperty("Accept", "application/json")
            if (cuerpo != null) {
                con.doOutput = true
                con.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                con.outputStream.use { it.write(cuerpo.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = con.responseCode
            val stream = if (code in 200..299) con.inputStream else con.errorStream
            val texto = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val m = try { JSONObject(texto).optString("mensaje") } catch (e: Exception) { "" }
                throw ApiError(m.ifEmpty { "Error $code" })
            }
            return texto
        } finally {
            con.disconnect()
        }
    }

    private fun <T> lista(texto: String, f: (JSONObject) -> T): List<T> {
        val a = JSONArray(texto)
        return List(a.length()) { f(a.getJSONObject(it)) }
    }

    private fun inst(o: JSONObject): Instrumento {
        val ps = o.getJSONArray("preguntas")
        return Instrumento(o.getInt("id"), o.getString("nombre"), o.getString("tipo"), o.getString("descripcion"), o.getString("edad"),
            o.getInt("minutos"), o.getString("estado"), o.getString("instrucciones"), List(ps.length()) { ps.getString(it) }, o.getBoolean("puntua"))
    }

    private fun app(o: JSONObject): Aplicacion {
        val r = o.getJSONArray("respuestas")
        return Aplicacion(
            id = o.getInt("id"),
            instrumentoId = o.getInt("instrumentoId"),
            alumnoId = o.getInt("alumnoId"),
            estudiante = o.getString("estudiante"),
            curso = o.getString("curso"),
            codigo = o.getString("codigo"),
            estado = o.getString("estado"),
            inicio = o.getString("inicio"),
            fin = o.getString("fin"),
            respuestas = List(r.length()) { r.getInt(it) },
            puntaje = if (o.isNull("puntaje")) null else o.getInt("puntaje"),
            observacion = o.getString("observacion")
        )
    }

    // ----- autenticación -----
    fun login(correo: String, clave: String): String =
        JSONObject(llamar("POST", "/auth/login", JSONObject().put("correo", correo).put("clave", clave))).getString("nombre")

    fun registro(nombre: String, correo: String, clave: String) {
        llamar("POST", "/auth/registro", JSONObject().put("nombre", nombre).put("correo", correo).put("clave", clave))
    }

    // ----- materiales -----
    fun instrumentos(): List<Instrumento> = lista(llamar("GET", "/instrumentos")) { inst(it) }

    fun instrumento(id: Int): Instrumento = inst(JSONObject(llamar("GET", "/instrumentos/$id")))

    fun guardarInstrumento(i: Instrumento) {
        val body = JSONObject().put("nombre", i.nombre).put("tipo", i.tipo).put("descripcion", i.descripcion).put("edad", i.edad)
            .put("minutos", i.minutos).put("estado", i.estado).put("instrucciones", i.instrucciones).put("puntua", i.puntua)
            .put("preguntas", JSONArray(i.preguntas))
        if (i.id == 0) llamar("POST", "/instrumentos", body) else llamar("PUT", "/instrumentos/${i.id}", body)
    }

    fun eliminarInstrumento(id: Int) { llamar("DELETE", "/instrumentos/$id") }

    // ----- alumnos -----
    fun alumnos(): List<Alumno> = lista(llamar("GET", "/alumnos")) { Alumno(it.getInt("id"), it.getString("identificador"), it.getString("curso")) }

    fun crearAlumno(ident: String, curso: String) {
        llamar("POST", "/alumnos", JSONObject().put("identificador", ident).put("curso", curso))
    }

    // ----- aplicaciones -----
    fun aplicaciones(): List<Aplicacion> = lista(llamar("GET", "/aplicaciones")) { app(it) }

    fun aplicacion(id: Int): Aplicacion = app(JSONObject(llamar("GET", "/aplicaciones/$id")))

    fun asignar(instId: Int, alumnoId: Int): Aplicacion =
        app(JSONObject(llamar("POST", "/aplicaciones", JSONObject().put("instrumentoId", instId).put("alumnoId", alumnoId))))

    fun ingresar(codigo: String): Aplicacion =
        app(JSONObject(llamar("POST", "/aplicaciones/ingresar", JSONObject().put("codigo", codigo))))

    fun responder(id: Int, respuestas: List<Int>) {
        llamar("POST", "/aplicaciones/$id/respuestas", JSONObject().put("respuestas", JSONArray(respuestas)))
    }

    fun observacion(id: Int, obs: String, revisada: Boolean) {
        llamar("PUT", "/aplicaciones/$id/observacion", JSONObject().put("observacion", obs).put("revisada", revisada))
    }

    fun registros(): List<Registro> =
        lista(llamar("GET", "/registros")) { Registro(it.getString("fecha"), it.getString("usuario"), it.getString("accion")) }

    fun todo() = Todo(instrumentos(), alumnos(), aplicaciones(), registros())
}
