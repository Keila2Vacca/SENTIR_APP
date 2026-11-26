package co.edu.ufpso.sentir.presentation.bandeja

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.ufpso.sentir.data.model.ResumenSolicitud
import co.edu.ufpso.sentir.ui.theme.SentirAzul
import co.edu.ufpso.sentir.ui.theme.SentirTexto
import co.edu.ufpso.sentir.ui.theme.SentirTextoSecundario

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReporteCard(
    reporte: ResumenSolicitud,
    onClick: () -> Unit,
) {
    val severidadColor = BandejaFormat.severidadColor(reporte.severidad)
    val tipoIcono = BandejaFormat.tipoIcon(reporte.tipo.codigo)

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(severidadColor.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = tipoIcono,
                    contentDescription = null,
                    tint = severidadColor,
                    modifier = Modifier.size(24.dp),
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = reporte.tipo.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SentirTexto,
                    )
                    SeveridadBadge(severidad = reporte.severidad)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${reporte.codigo}  •  ${BandejaFormat.estadoTexto(reporte.estado)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SentirAzul,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = BandejaFormat.ubicacionTexto(reporte.ubicacion),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SentirTexto,
                    maxLines = 2,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = BandejaFormat.tiempoRelativo(reporte.fechaHoraDispositivo),
                        fontSize = 12.sp,
                        color = SentirTextoSecundario,
                    )
                    if (reporte.diferida) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .background(
                                    Color(0xFFFDE68A),
                                    RoundedCornerShape(50),
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "Diferida",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7C4A03),
                            )
                        }
                    }
                }
            }
        }
    }
}
