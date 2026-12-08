package com.example

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.Instant
import java.util.Base64

object ReporteRepository {

    const val FOTO = "REPORTE"
    const val EVIDENCIA = "EVIDENCIA"

    private fun ResultRow.aDto(imagenes: Map<Int, List<String>>): ReporteDto {
        val idReporte = this[ReportesTable.id]
        val tipos = imagenes[idReporte].orEmpty()
        return ReporteDto(
            id = idReporte,
            usuarioId = this[ReportesTable.usuarioId],
            categoria = this[ReportesTable.categoria],
            descripcion = this[ReportesTable.descripcion],
            latitud = this[ReportesTable.latitud],
            longitud = this[ReportesTable.longitud],
            estatus = this[ReportesTable.estatus],
            creadoEn = this[ReportesTable.creadoEn],
            tieneFoto = FOTO in tipos,
            tieneEvidencia = EVIDENCIA in tipos
        )
    }

    // Qué reportes tienen foto o evidencia, sin leer las imágenes
    private fun tiposConImagen(): Map<Int, List<String>> =
        FotosTable.select(FotosTable.reporteId, FotosTable.tipo)
            .map { it[FotosTable.reporteId] to it[FotosTable.tipo] }
            .groupBy({ it.first }, { it.second })

    fun crear(req: ReporteRequest): ReporteDto = transaction {
        val nuevoId = ReportesTable.insert {
            it[usuarioId] = req.usuarioId
            it[categoria] = req.categoria
            it[descripcion] = req.descripcion
            it[latitud] = req.latitud
            it[longitud] = req.longitud
            it[estatus] = Estatus.PENDIENTE.name
            it[creadoEn] = Instant.now().toString()
        }.get(ReportesTable.id)

        ReportesTable.selectAll().where(ReportesTable.id eq nuevoId).single().aDto(emptyMap())
    }

    fun listarPorUsuario(usuarioId: Int): List<ReporteDto> = transaction {
        val imagenes = tiposConImagen()
        ReportesTable.selectAll()
            .where(ReportesTable.usuarioId eq usuarioId)
            .orderBy(ReportesTable.id to SortOrder.DESC)
            .map { it.aDto(imagenes) }
    }

    fun listarTodos(): List<ReporteDto> = transaction {
        val imagenes = tiposConImagen()
        ReportesTable.selectAll()
            .orderBy(ReportesTable.id to SortOrder.DESC)
            .map { it.aDto(imagenes) }
    }

    fun cambiarEstatus(id: Int, nuevo: String): Boolean = transaction {
        ReportesTable.update({ ReportesTable.id eq id }) { it[estatus] = nuevo } > 0
    }

    // Guarda (o reemplaza) la foto o la evidencia de un reporte
    fun guardarImagen(idReporte: Int, tipo: String, bytes: ByteArray): Boolean = transaction {
        val existe = ReportesTable.selectAll().where(ReportesTable.id eq idReporte).count() > 0
        if (!existe) return@transaction false

        FotosTable.deleteWhere { (FotosTable.reporteId eq idReporte) and (FotosTable.tipo eq tipo) }
        FotosTable.insert {
            it[FotosTable.reporteId] = idReporte
            it[FotosTable.tipo] = tipo
            it[datos] = Base64.getEncoder().encodeToString(bytes)
        }
        true
    }

    fun imagen(idReporte: Int, tipo: String): ByteArray? = transaction {
        FotosTable.selectAll()
            .where((FotosTable.reporteId eq idReporte) and (FotosTable.tipo eq tipo))
            .singleOrNull()
            ?.let { Base64.getDecoder().decode(it[FotosTable.datos]) }
    }
}