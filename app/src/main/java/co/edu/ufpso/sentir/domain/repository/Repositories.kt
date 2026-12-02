package co.edu.ufpso.sentir.domain.repository

import co.edu.ufpso.sentir.data.model.Aceptacion
import co.edu.ufpso.sentir.data.model.Apoyo
import co.edu.ufpso.sentir.data.model.Asignacion
import co.edu.ufpso.sentir.data.model.Inventario
import co.edu.ufpso.sentir.data.model.ListaApoyos
import co.edu.ufpso.sentir.data.model.NuevaAsignacion
import co.edu.ufpso.sentir.data.model.NuevoApoyo
import co.edu.ufpso.sentir.data.model.Observacion
import co.edu.ufpso.sentir.data.model.ResumenSolicitud
import co.edu.ufpso.sentir.data.model.SolicitudDetalle
import co.edu.ufpso.sentir.data.model.Unidad
import co.edu.ufpso.sentir.domain.model.BandejaTab
import co.edu.ufpso.sentir.domain.model.SeveridadFiltro
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val session: StateFlow<co.edu.ufpso.sentir.data.model.StoredSession?>
    suspend fun iniciarSesion(identificador: String, contrasena: String): Result<Unit>
}

interface BandejaRepository {
    suspend fun cargar(
        tab: BandejaTab,
        severidad: SeveridadFiltro,
    ): Result<List<ResumenSolicitud>>

    /** Reportes en estado pendiente para la campana de notificaciones. */
    suspend fun pendientes(): Result<List<ResumenSolicitud>>

    /** Emergencias en atención para el selector de apoyo. */
    suspend fun enAtencion(): Result<List<ResumenSolicitud>>
}

interface ReporteRepository {
    suspend fun detalle(id: String): Result<SolicitudDetalle>
    suspend fun tomar(id: String): Result<SolicitudDetalle>
    suspend fun atender(id: String): Result<SolicitudDetalle>
    suspend fun descartar(id: String, motivo: String): Result<SolicitudDetalle>
    suspend fun cambiarSeveridad(id: String, severidad: String): Result<SolicitudDetalle>
    suspend fun observar(id: String, texto: String): Result<Observacion>
}

interface RecursosRepository {
    suspend fun inventario(): Result<Inventario>
    suspend fun unidades(categoria: String? = null): Result<List<Unidad>>
    suspend fun asignar(solicitudId: String, unidadIds: List<String>): Result<Asignacion>
    suspend fun asignacionesActivas(solicitudId: String): Result<List<Asignacion>>
    suspend fun finalizarAsignacion(id: String): Result<Asignacion>
    suspend fun liberarAsignaciones(solicitudId: String)
    suspend fun pedirApoyo(apoyo: NuevoApoyo): Result<Apoyo>
    suspend fun apoyos(): Result<ListaApoyos>
    suspend fun sumarme(id: String, personas: Int): Result<Apoyo>
    suspend fun cancelarApoyo(id: String): Result<Apoyo>
}

interface DispositivosRepository {
    suspend fun registrar(tokenFcm: String): Result<Unit>
    suspend fun eliminar(tokenFcm: String): Result<Unit>
}
