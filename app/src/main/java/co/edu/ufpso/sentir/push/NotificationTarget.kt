package co.edu.ufpso.sentir.push

import android.content.Intent

/** Datos que trae una notificación push y que llevan a la pantalla correcta. */
data class NotificationTarget(
    val evento: String? = null,
    val solicitudId: String? = null,
    val apoyoId: String? = null,
    val codigo: String? = null,
    val severidad: String? = null,
) {
    companion object {
        const val EXTRA_EVENTO = "evento"
        const val EXTRA_SOLICITUD_ID = "solicitud_id"
        const val EXTRA_APOYO_ID = "apoyo_id"
        const val EXTRA_CODIGO = "codigo"
        const val EXTRA_SEVERIDAD = "severidad"

        fun fromIntent(intent: Intent?): NotificationTarget? {
            val extras = intent?.extras ?: return null
            val solicitud = extras.getString(EXTRA_SOLICITUD_ID)
            val apoyo = extras.getString(EXTRA_APOYO_ID)
            if (solicitud.isNullOrBlank() && apoyo.isNullOrBlank()) return null
            return NotificationTarget(
                evento = extras.getString(EXTRA_EVENTO),
                solicitudId = solicitud,
                apoyoId = apoyo,
                codigo = extras.getString(EXTRA_CODIGO),
                severidad = extras.getString(EXTRA_SEVERIDAD),
            )
        }

        fun fromData(data: Map<String, String>): NotificationTarget? {
            val solicitud = data[EXTRA_SOLICITUD_ID]
            val apoyo = data[EXTRA_APOYO_ID]
            if (solicitud.isNullOrBlank() && apoyo.isNullOrBlank()) return null
            return NotificationTarget(
                evento = data[EXTRA_EVENTO],
                solicitudId = solicitud,
                apoyoId = apoyo,
                codigo = data[EXTRA_CODIGO],
                severidad = data[EXTRA_SEVERIDAD],
            )
        }
    }
}
