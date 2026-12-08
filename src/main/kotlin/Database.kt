package com.example

import io.ktor.server.application.Application
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object UsuariosTable : Table("usuarios") {
    val id = integer("id").autoIncrement()
    val usuario = varchar("usuario", 50).uniqueIndex()
    val password = varchar("password", 100)
    val rol = varchar("rol", 20)
    val nombre = varchar("nombre", 100)
    override val primaryKey = PrimaryKey(id)
}

object ReportesTable : Table("reportes") {
    val id = integer("id").autoIncrement()
    val usuarioId = reference("usuario_id", UsuariosTable.id)
    val categoria = varchar("categoria", 20)
    val descripcion = varchar("descripcion", 500)
    val latitud = double("latitud")
    val longitud = double("longitud")
    val estatus = varchar("estatus", 20).default(Estatus.PENDIENTE.name)
    val creadoEn = varchar("creado_en", 40)
    override val primaryKey = PrimaryKey(id)
}

object FotosTable : Table("fotos") {
    val id = integer("id").autoIncrement()
    val reporteId = reference("reporte_id", ReportesTable.id)
    val tipo = varchar("tipo", 20)      // REPORTE o EVIDENCIA
    val datos = text("datos")           // imagen JPEG en base64
    override val primaryKey = PrimaryKey(id)
}

object DatabaseFactory {
    fun init() {
        val host = System.getenv("DB_HOST") ?: error("Falta la variable DB_HOST")
        val port = System.getenv("DB_PORT") ?: "3306"
        val name = System.getenv("DB_NAME") ?: error("Falta la variable DB_NAME")
        val user = System.getenv("DB_USER") ?: error("Falta la variable DB_USER")
        val pass = System.getenv("DB_PASSWORD") ?: error("Falta la variable DB_PASSWORD")

        Database.connect(
            "jdbc:postgresql://$host:$port/$name",
            driver = "org.postgresql.Driver",
            user = user,
            password = pass
        )

        transaction {
            SchemaUtils.create(UsuariosTable, ReportesTable, FotosTable)
            // Si la tabla está vacía, se llena con los usuarios de usuarios.json
            if (UsuariosTable.selectAll().count() == 0L) {
                val texto = object {}.javaClass.getResource("/usuarios.json")!!.readText()
                Json.decodeFromString<List<Usuario>>(texto).forEach { u ->
                    UsuariosTable.insert {
                        it[usuario] = u.usuario
                        it[password] = u.password
                        it[rol] = u.rol
                        it[nombre] = u.nombre
                    }
                }
            }
        }
    }
}

fun Application.configureDatabases() {
    DatabaseFactory.init()
}