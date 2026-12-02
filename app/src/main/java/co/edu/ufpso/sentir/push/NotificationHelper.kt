package co.edu.ufpso.sentir.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import co.edu.ufpso.sentir.MainActivity
import co.edu.ufpso.sentir.R

object NotificationHelper {
    const val CANAL_EMERGENCIAS = "emergencias"

    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val canal = NotificationChannel(
            CANAL_EMERGENCIAS,
            "Emergencias y apoyo",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Avisos de emergencias críticas, altas y pedidos de apoyo"
            enableVibration(true)
            setShowBadge(true)
        }
        manager.createNotificationChannel(canal)
    }

    fun mostrar(context: Context, target: NotificationTarget) {
        crearCanal(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NotificationTarget.EXTRA_EVENTO, target.evento)
            putExtra(NotificationTarget.EXTRA_SOLICITUD_ID, target.solicitudId)
            putExtra(NotificationTarget.EXTRA_APOYO_ID, target.apoyoId)
            putExtra(NotificationTarget.EXTRA_CODIGO, target.codigo)
            putExtra(NotificationTarget.EXTRA_SEVERIDAD, target.severidad)
        }
        val pending = PendingIntent.getActivity(
            context,
            (target.solicitudId ?: target.apoyoId ?: "sentir").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val esApoyo = target.evento?.startsWith("apoyo") == true || target.apoyoId != null
        val titulo = when {
            esApoyo -> "Pedido de apoyo"
            target.severidad == "critico" -> "Emergencia crítica"
            target.severidad == "alto" -> "Emergencia alta"
            else -> "Nueva emergencia"
        }
        val codigo = target.codigo?.let { " · $it" }.orEmpty()
        val cuerpo = if (esApoyo) {
            "Un compañero necesita refuerzos$codigo"
        } else {
            "Se registró una nueva solicitud$codigo. Abre SENTIR para atenderla."
        }

        val notificacion = NotificationCompat.Builder(context, CANAL_EMERGENCIAS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                (target.solicitudId ?: target.apoyoId ?: "sentir").hashCode(),
                notificacion,
            )
        }
    }
}
