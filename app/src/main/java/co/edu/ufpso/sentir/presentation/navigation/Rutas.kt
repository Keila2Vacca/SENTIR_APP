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
data object RutaPerfil : RutaSentir
