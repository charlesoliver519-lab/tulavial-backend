package com.example

import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    }
}