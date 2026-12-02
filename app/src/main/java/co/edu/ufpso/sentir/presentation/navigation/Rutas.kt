package co.edu.ufpso.sentir.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface RutaSentir : NavKey

@Serializable
data object RutaCargando : RutaSentir

@Serializable
data object RutaLogin : RutaSentir

@Serializable
data object RutaBandeja : RutaSentir

@Serializable
data class RutaDetalle(val id: String) : RutaSentir

@Serializable
data object RutaApoyo : RutaSentir

@Serializable
data object RutaHistorial : RutaSentir

@Serializable
data object RutaInventario : RutaSentir

@Serializable
data class RutaPersona(
    val idCiudadano: String,
    val solicitudId: String,
    val codigo: String,
    val severidad: String,
    val tipoNombre: String,
    val nombreCiudadano: String,
    val direccion: String? = null,
) : RutaSentir
