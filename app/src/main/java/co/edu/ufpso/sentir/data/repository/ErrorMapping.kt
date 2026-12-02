package co.edu.ufpso.sentir.data.repository

import co.edu.ufpso.sentir.data.network.SentirError
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Nombre del operador que ya tomó el reporte (409 SOLICITUD_YA_TOMADA). */
fun SentirError.Http.nombreResponsable(): String? {
    val detalles = this.detalles ?: return null
    val responsable = runCatching { detalles.jsonObject["responsable"]?.jsonObject }.getOrNull()
        ?: return null
    return runCatching {
        responsable["nombre_completo"]?.jsonPrimitive?.contentOrNull
    }.getOrNull()
}

/** Primer `problema` de un 422 DATOS_INVALIDOS. */
fun SentirError.Http.primerProblema(): String? {
    val detalles = this.detalles ?: return null
    val lista = runCatching { detalles.jsonArray }.getOrNull() ?: return null
    return lista.firstOrNull()?.let { item ->
        runCatching {
            item.jsonObject["problema"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }
}

fun JsonElement?.campo(nombre: String): String? {
    val obj = this ?: return null
    return runCatching { obj.jsonObject[nombre]?.jsonPrimitive?.contentOrNull }.getOrNull()
}
