package com.example

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.Instant

object ReporteRepository {

    private fun ResultRow.aDto() = ReporteDto(
        id = this[ReportesTable.id],
        usuarioId = this[ReportesTable.usuarioId],
        categoria = this[ReportesTable.categoria],
        descripcion = this[ReportesTable.descripcion],
        latitud = this[ReportesTable.latitud],
        longitud = this[ReportesTable.longitud],
        estatus = this[ReportesTable.estatus],
        creadoEn = this[ReportesTable.creadoEn]
    )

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

        ReportesTable.selectAll().where(ReportesTable.id eq nuevoId).single().aDto()
    }

    fun listarPorUsuario(usuarioId: Int): List<ReporteDto> = transaction {
        ReportesTable.selectAll()
            .where(ReportesTable.usuarioId eq usuarioId)
            .orderBy(ReportesTable.id to SortOrder.DESC)
            .map { it.aDto() }
    }

    fun listarTodos(): List<ReporteDto> = transaction {
        ReportesTable.selectAll()
            .orderBy(ReportesTable.id to SortOrder.DESC)
            .map { it.aDto() }
    }

    fun cambiarEstatus(id: Int, nuevo: String): Boolean = transaction {
        ReportesTable.update({ ReportesTable.id eq id }) { it[estatus] = nuevo } > 0
    }
}