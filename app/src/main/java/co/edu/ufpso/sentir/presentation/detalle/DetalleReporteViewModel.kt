package co.edu.ufpso.sentir.presentation.detalle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.ufpso.sentir.data.model.SolicitudDetalle
import co.edu.ufpso.sentir.data.network.SentirError
import co.edu.ufpso.sentir.data.network.mensajeParaUi
import co.edu.ufpso.sentir.data.realtime.EventoRealtime
import co.edu.ufpso.sentir.data.realtime.RealtimeClient
import co.edu.ufpso.sentir.data.repository.SessionManager
import co.edu.ufpso.sentir.data.repository.nombreResponsable
import co.edu.ufpso.sentir.data.repository.primerProblema
import co.edu.ufpso.sentir.domain.repository.RecursosRepository
import co.edu.ufpso.sentir.domain.repository.ReporteRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetalleUiState(
    val detalle: SolicitudDetalle? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val operadorId: String? = null,
    val accionEnCurso: Boolean = false,
    val errorAccion: String? = null,
    val mensajeExito: String? = null,
    val dialogoDescarte: Boolean = false,
    val motivoDescarte: String = "",
    val observacionTexto: String = "",
    val enviandoObservacion: Boolean = false,
    val errorObservacion: String? = null,
    val dialogoSeveridad: Boolean = false,
) {
    val estado: String get() = detalle?.estado.orEmpty()
    val esResponsable: Boolean
        get() = detalle?.responsable != null && detalle.responsable.id == operadorId
    val cerrado: Boolean get() = estado == "atendido" || estado == "descartado"
    val puedeTomar: Boolean get() = estado == "pendiente"
    val puedeAtender: Boolean get() = estado == "en_atencion" && esResponsable
    val puedeDescartar: Boolean get() = estado == "pendiente" || puedeAtender
}

class DetalleReporteViewModel(
    private val id: String,
    private val reporteRepository: ReporteRepository,
    private val recursosRepository: RecursosRepository,
    private val sessionManager: SessionManager,
    private val realtimeClient: RealtimeClient,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        DetalleUiState(operadorId = sessionManager.session.value?.usuario?.id),
    )
    val uiState: StateFlow<DetalleUiState> = _uiState.asStateFlow()

    private var cargaJob: Job? = null

    init {
        cargar()
        observarRealtime()
        viewModelScope.launch {
            sessionManager.session.collect { sesion ->
                _uiState.update { it.copy(operadorId = sesion?.usuario?.id) }
            }
        }
    }

    private fun observarRealtime() {
        viewModelScope.launch {
            realtimeClient.eventos.collect { evento ->
                when (evento) {
                    is EventoRealtime.Autenticado -> cargar(silencioso = true)
                    is EventoRealtime.Evento -> when (evento.nombre) {
                        "solicitud.estado_cambiado",
                        "solicitud.severidad_cambiada",
                        -> cargar(silencioso = true)

                        else -> Unit
                    }

                    else -> Unit
                }
            }
        }
    }

    fun cargar(silencioso: Boolean = false) {
        cargaJob?.cancel()
        cargaJob = viewModelScope.launch {
            if (!silencioso) _uiState.update { it.copy(cargando = true, error = null) }
            reporteRepository.detalle(id).fold(
                onSuccess = { detalle ->
                    _uiState.update {
                        it.copy(detalle = detalle, cargando = false, error = null)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            error = error.mensajeParaUi(),
                        )
                    }
                },
            )
        }
    }

    fun tomar() = ejecutarAccion("Reporte tomado. Ahora eres el responsable.") {
        reporteRepository.tomar(id)
    }

    fun atender() = ejecutarAccion("Reporte marcado como atendido.") {
        reporteRepository.atender(id)
    }

    fun abrirDialogoDescarte() {
        _uiState.update {
            it.copy(dialogoDescarte = true, motivoDescarte = "", errorAccion = null)
        }
    }

    fun cerrarDialogoDescarte() {
        _uiState.update { it.copy(dialogoDescarte = false, motivoDescarte = "") }
    }

    fun cambiarMotivoDescarte(valor: String) {
        _uiState.update { it.copy(motivoDescarte = valor.take(500)) }
    }

    fun confirmarDescarte() {
        val motivo = _uiState.value.motivoDescarte.trim()
        if (motivo.isBlank()) {
            _uiState.update { it.copy(errorAccion = "Escribe el motivo para descartar el reporte") }
            return
        }
        _uiState.update { it.copy(dialogoDescarte = false) }
        ejecutarAccion("Reporte descartado.") {
            reporteRepository.descartar(id, motivo)
        }
    }

    fun abrirDialogoSeveridad() {
        _uiState.update { it.copy(dialogoSeveridad = true) }
    }

    fun cerrarDialogoSeveridad() {
        _uiState.update { it.copy(dialogoSeveridad = false) }
    }

    fun cambiarSeveridad(severidad: String) {
        _uiState.update { it.copy(dialogoSeveridad = false, accionEnCurso = true) }
        viewModelScope.launch {
            reporteRepository.cambiarSeveridad(id, severidad).fold(
                onSuccess = { detalle ->
                    _uiState.update {
                        it.copy(
                            detalle = detalle,
                            accionEnCurso = false,
                            mensajeExito = "Severidad actualizada.",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(accionEnCurso = false) }
                    manejarErrorAccion(error)
                },
            )
        }
    }

    private fun ejecutarAccion(
        mensajeExito: String,
        accion: suspend () -> Result<SolicitudDetalle>,
    ) {
        if (_uiState.value.accionEnCurso) return
        _uiState.update { it.copy(accionEnCurso = true, errorAccion = null) }
        viewModelScope.launch {
            accion().fold(
                onSuccess = { detalle ->
                    _uiState.update {
                        it.copy(
                            detalle = detalle,
                            accionEnCurso = false,
                            mensajeExito = mensajeExito,
                        )
                    }
                    // Las unidades no se liberan solas al cerrar el reporte.
                    if (detalle.estado == "atendido" || detalle.estado == "descartado") {
                        recursosRepository.liberarAsignaciones(id)
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(accionEnCurso = false) }
                    manejarErrorAccion(error)
                },
            )
        }
    }

    private fun manejarErrorAccion(error: Throwable) {
        val http = error as? SentirError.Http
        val mensaje = when {
            http == null -> error.message ?: "No fue posible completar la acción"

            http.codigo == "SOLICITUD_YA_TOMADA" -> {
                val nombre = http.nombreResponsable()
                if (nombre != null) {
                    "Este reporte ya está siendo atendido por $nombre."
                } else {
                    "Este reporte ya está siendo atendido por otro operador."
                }
            }

            http.codigo == "TRANSICION_INVALIDA" ->
                "El reporte cambió mientras lo veías. Actualizamos la información."

            http.codigo == "NO_ES_RESPONSABLE" ->
                "Solo el operador responsable puede cerrar este reporte."

            http.codigo == "SOLICITUD_CERRADA" -> "El reporte ya está cerrado."

            http.codigo == "DATOS_INVALIDOS" ->
                http.primerProblema() ?: "Faltan datos para completar la acción."

            http.status == 404 -> "El reporte ya no existe."

            else -> http.msg
        }

        _uiState.update { it.copy(errorAccion = mensaje) }

        if (http?.codigo == "SOLICITUD_YA_TOMADA" ||
            http?.codigo == "TRANSICION_INVALIDA" ||
            http?.status == 404
        ) {
            cargar(silencioso = true)
        }
    }

    fun cambiarObservacion(valor: String) {
        _uiState.update { it.copy(observacionTexto = valor.take(500), errorObservacion = null) }
    }

    fun agregarObservacion() {
        val texto = _uiState.value.observacionTexto.trim()
        if (texto.isEmpty()) {
            _uiState.update { it.copy(errorObservacion = "Escribe una observación") }
            return
        }
        if (_uiState.value.enviandoObservacion) return

        viewModelScope.launch {
            _uiState.update { it.copy(enviandoObservacion = true, errorObservacion = null) }
            reporteRepository.observar(id, texto).fold(
                onSuccess = { observacion ->
                    _uiState.update { estado ->
                        val detalle = estado.detalle
                        estado.copy(
                            detalle = detalle?.copy(
                                observaciones = detalle.observaciones + observacion,
                            ),
                            observacionTexto = "",
                            enviandoObservacion = false,
                            mensajeExito = "Observación agregada.",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            enviandoObservacion = false,
                            errorObservacion = error.message
                                ?: "No fue posible guardar la observación",
                        )
                    }
                },
            )
        }
    }

    fun descartarMensajeExito() {
        _uiState.update { it.copy(mensajeExito = null) }
    }

    fun descartarErrorAccion() {
        _uiState.update { it.copy(errorAccion = null) }
    }
}
