package com.example

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object UsuarioRepository {
    fun validar(usuario: String, password: String): Usuario? = transaction {
        UsuariosTable.selectAll()
            .where((UsuariosTable.usuario eq usuario) and (UsuariosTable.password eq password))
            .map { f ->
                Usuario(
                    id = f[UsuariosTable.id],
                    usuario = f[UsuariosTable.usuario],
                    password = f[UsuariosTable.password],
                    rol = f[UsuariosTable.rol],
                    nombre = f[UsuariosTable.nombre]
                )
            }
            .singleOrNull()
    }
}