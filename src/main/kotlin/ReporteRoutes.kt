package com.example

import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.ktor.server.application.ApplicationCall

fun Route.reporteRoutes() {
    route("/reportes") {

        // Crear un reporte (ciudadano)
        post {
            val req = call.receive<ReporteRequest>()
            if (Categoria.entries.none { it.name == req.categoria } || req.descripcion.isBlank()) {
                call.respond(HttpStatusCode.BadRequest, MensajeResponse(false, "Datos del reporte no válidos"))
                return@post
            }
            val creado = withContext(Dispatchers.IO) { ReporteRepository.crear(req) }
            call.respond(HttpStatusCode.Created, creado)
        }

        // /reportes?usuarioId=1 devuelve los de ese usuario; sin parámetro, todos
        get {
            val usuarioId = call.request.queryParameters["usuarioId"]?.toIntOrNull()
            val lista = withContext(Dispatchers.IO) {
                if (usuarioId != null) ReporteRepository.listarPorUsuario(usuarioId)
                else ReporteRepository.listarTodos()
            }
            call.respond(lista)
        }

        // Cambiar el estatus (administrador y supervisor)
        put("/{id}/estatus") {
            val id = call.parameters["id"]?.toIntOrNull()
            val body = call.receive<EstatusRequest>()
            if (id == null || Estatus.entries.none { it.name == body.estatus }) {
                call.respond(HttpStatusCode.BadRequest, MensajeResponse(false, "Estatus no válido"))
                return@put
            }
            val actualizado = withContext(Dispatchers.IO) { ReporteRepository.cambiarEstatus(id, body.estatus) }
            if (actualizado) call.respond(MensajeResponse(true, "Estatus actualizado"))
            else call.respond(HttpStatusCode.NotFound, MensajeResponse(false, "Reporte no encontrado"))
        }

        // La imagen va como cuerpo de la petición (JPEG)
        post("/{id}/foto") { guardarImagen(call, ReporteRepository.FOTO) }
        post("/{id}/evidencia") { guardarImagen(call, ReporteRepository.EVIDENCIA) }
        get("/{id}/foto") { responderImagen(call, ReporteRepository.FOTO) }
        get("/{id}/evidencia") { responderImagen(call, ReporteRepository.EVIDENCIA) }

    }
}

private const val MAX_IMAGEN_BYTES = 3_000_000

private suspend fun guardarImagen(call: ApplicationCall, tipo: String) {
    val id = call.parameters["id"]?.toIntOrNull()
    if (id == null) {
        call.respond(HttpStatusCode.BadRequest, MensajeResponse(false, "Id no válido"))
        return
    }
    val bytes = call.receive<ByteArray>()
    if (bytes.isEmpty() || bytes.size > MAX_IMAGEN_BYTES) {
        call.respond(HttpStatusCode.BadRequest, MensajeResponse(false, "Imagen no válida o demasiado grande"))
        return
    }
    val guardada = withContext(Dispatchers.IO) { ReporteRepository.guardarImagen(id, tipo, bytes) }
    if (guardada) call.respond(MensajeResponse(true, "Imagen guardada"))
    else call.respond(HttpStatusCode.NotFound, MensajeResponse(false, "Reporte no encontrado"))
}

private suspend fun responderImagen(call: ApplicationCall, tipo: String) {
    val id = call.parameters["id"]?.toIntOrNull()
    if (id == null) {
        call.respond(HttpStatusCode.BadRequest, MensajeResponse(false, "Id no válido"))
        return
    }
    val bytes = withContext(Dispatchers.IO) { ReporteRepository.imagen(id, tipo) }
    if (bytes == null) call.respond(HttpStatusCode.NotFound, MensajeResponse(false, "Sin imagen"))
    else call.respondBytes(bytes, ContentType.Image.JPEG)
}