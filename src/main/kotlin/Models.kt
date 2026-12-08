package com.example

import kotlinx.serialization.Serializable

@Serializable
data class Usuario(
    val id: Int,
    val usuario: String,
    val password: String,
    val rol: String,
    val nombre: String
)

@Serializable
data class LoginRequest(val usuario: String, val password: String)

// No se devuelve la contraseña al cliente
@Serializable
data class UsuarioDto(val id: Int, val nombre: String, val rol: String)

@Serializable
data class LoginResponse(
    val exito: Boolean,
    val mensaje: String,
    val usuario: UsuarioDto? = null
)

enum class Categoria { BACHE, ALUMBRADO }
enum class Estatus { PENDIENTE, EN_REVISION, EN_REPARACION, RESUELTO }

@Serializable
data class ReporteRequest(
    val usuarioId: Int,
    val categoria: String,
    val descripcion: String,
    val latitud: Double,
    val longitud: Double
)

@Serializable
data class ReporteDto(
    val id: Int,
    val usuarioId: Int,
    val categoria: String,
    val descripcion: String,
    val latitud: Double,
    val longitud: Double,
    val estatus: String,
    val creadoEn: String,
    val tieneFoto: Boolean = false,
    val tieneEvidencia: Boolean = false
)

@Serializable
data class EstatusRequest(val estatus: String)

@Serializable
data class MensajeResponse(val exito: Boolean, val mensaje: String)