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
            SchemaUtils.create(UsuariosTable)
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