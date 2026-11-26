package co.edu.ufpso.sentir.domain.repository

import co.edu.ufpso.sentir.data.model.ResumenSolicitud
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
}
