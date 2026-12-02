package co.edu.ufpso.sentir.presentation.apoyo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.ufpso.sentir.data.model.Apoyo
import co.edu.ufpso.sentir.data.model.NuevoApoyo
import co.edu.ufpso.sentir.data.model.ReferenciaApoyo
import co.edu.ufpso.sentir.data.model.ResumenSolicitud
import co.edu.ufpso.sentir.data.network.SentirError
import co.edu.ufpso.sentir.data.network.mensajeParaUi
import co.edu.ufpso.sentir.data.realtime.EventoRealtime
import co.edu.ufpso.sentir.data.realtime.RealtimeClient
import co.edu.ufpso.sentir.data.repository.SessionManager
import co.edu.ufpso.sentir.data.repository.primerProblema
import co.edu.ufpso.sentir.domain.repository.BandejaRepository
import co.edu.ufpso.sentir.domain.repository.RecursosRepository
import co.edu.ufpso.sentir.domain.repository.ReporteRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ApoyoUiState(
    val operadorId: String? = null,
    val emergencias: List<ResumenSolicitud> = emptyList(),
    val cargandoEmergencias: Boolean = true,
    val errorEmergencias: String? = null,
    val emergenciaId: String? = null,
    val tiposSeleccionados: Set<String> = emptySet(),
    val personalAdicional: Int = 1,
    val prioridad: String = "alto",
    val mensaje: String = "",
    val enviando: Boolean = false,
    val errorFormulario: String? = null,
    val apoyos: List<Apoyo> = emptyList(),
    val referencia: ReferenciaApoyo? = null,
    val cargandoApoyos: Boolean = true,
    val errorApoyos: String? = null,
    val personasPorApoyo: Map<String, Int> = emptyMap(),
    val accionApoyoId: String? = null,
    val mensajeExito: String? = null,
    val errorAccion: String? = null,
) {
    val emergenciaSeleccionada: ResumenSolicitud?
        get() = emergencias.firstOrNull { it.id == emergenciaId }

    fun personasPara(apoyo: Apoyo): Int =
        (personasPorApoyo[apoyo.id] ?: 1).coerceIn(1, apoyo.faltan.coerceAtLeast(1))
}

class ApoyoViewModel(
    private val bandejaRepository: BandejaRepository,
    private val reporteRepository: ReporteRepository,
    private val recursosRepository: RecursosRepository,
    private val sessionManager: SessionManager,
    private val realtimeClient: RealtimeClient,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ApoyoUiState())
    val uiState: StateFlow<ApoyoUiState> = _uiState.asStateFlow()

    init {
        _uiState.update { it.copy(operadorId = sessionManager.session.value?.usuario?.id) }
        if (_uiState.value.operadorId != null) cargarEmergencias()
        cargarApoyos()
        observarRealtime()
        viewModelScope.launch {
            sessionManager.session.collect { sesion ->
                val id = sesion?.usuario?.id
                val anterior = _uiState.value.operadorId
                _uiState.update { it.copy(operadorId = id) }
                // Al restaurarse la sesión se conocen las emergencias propias.
                if (id != null && id != anterior) cargarEmergencias()
            }
        }
    }

    private fun observarRealtime() {
        viewModelScope.launch {
            realtimeClient.eventos.collect { evento ->
                when (evento) {
                    is EventoRealtime.Autenticado -> {
                        cargarEmergencias()
                        cargarApoyos()
                    }

                    is EventoRealtime.Evento -> when (evento.nombre) {
                        "apoyo.solicitado", "apoyo.actualizado" -> cargarApoyos()
                        "solicitud.estado_cambiado" -> cargarEmergencias()
                        else -> Unit
                    }

                    else -> Unit
                }
            }
        }
    }

    fun cargarEmergencias() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargandoEmergencias = true, errorEmergencias = null) }
            val miId = _uiState.value.operadorId ?: sessionManager.session.value?.usuario?.id
            if (miId.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        emergencias = emptyList(),
                        emergenciaId = null,
                        cargandoEmergencias = false,
                    )
                }
                return@launch
            }

            val resultado = bandejaRepository.enAtencion()
            val lista = resultado.getOrNull()
            if (lista == null) {
                val mensaje = resultado.exceptionOrNull()?.mensajeParaUi()
                    ?: "No fue posible cargar tus emergencias activas"
                _uiState.update {
                    it.copy(cargandoEmergencias = false, errorEmergencias = mensaje)
                }
                return@launch
            }

            val propias = soloMisEmergencias(lista, miId)
            _uiState.update { estado ->
                val seleccion = estado.emergenciaId?.takeIf { id ->
                    propias.any { it.id == id }
                } ?: propias.firstOrNull()?.id
                estado.copy(
                    emergencias = propias,
                    emergenciaId = seleccion,
                    cargandoEmergencias = false,
                    errorEmergencias = null,
                )
            }
        }
    }

    /**
     * Devuelve únicamente los reportes en atención donde el operador
     * autenticado es el responsable, comparando siempre `responsable.id`
     * contra su id. Así nunca se ofrece un reporte tomado por otro compañero
     * (el backend respondería 403 NO_ES_RESPONSABLE).
     *
     * Si la bandeja no trae el campo `responsable`, se confirma la propiedad
     * con el detalle del reporte, que sí lo trae, en tandas pequeñas.
     */
    private suspend fun soloMisEmergencias(
        lista: List<ResumenSolicitud>,
        miId: String,
    ): List<ResumenSolicitud> {
        // Camino rápido: la bandeja ya informa quién es el responsable.
        if (lista.any { it.responsable != null }) {
            return lista.filter { it.responsable?.id == miId }
        }

        // Camino de respaldo: se pregunta al detalle.
        val propias = mutableListOf<ResumenSolicitud>()
        lista.chunked(6).forEach { grupo ->
            val verificadas = coroutineScope {
                grupo.map { resumen ->
                    async {
                        reporteRepository.detalle(resumen.id).getOrNull()
                            ?.responsable
                            ?.takeIf { it.id == miId }
                            ?.let { responsable -> resumen.copy(responsable = responsable) }
                    }
                }.awaitAll()
            }
            propias += verificadas.filterNotNull()
        }
        return propias
    }

    fun cargarApoyos() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargandoApoyos = true, errorApoyos = null) }
            recursosRepository.apoyos().fold(
                onSuccess = { lista ->
                    _uiState.update {
                        it.copy(
                            apoyos = lista.elementos,
                            referencia = lista.referencia,
                            cargandoApoyos = false,
                            errorApoyos = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            cargandoApoyos = false,
                            errorApoyos = error.message
                                ?: "No fue posible cargar las solicitudes de apoyo",
                        )
                    }
                },
            )
        }
    }

    fun seleccionarEmergencia(id: String) {
        _uiState.update { it.copy(emergenciaId = id, errorFormulario = null) }
    }

    fun alternarTipo(tipo: String) {
        _uiState.update { estado ->
            val tipos = if (tipo in estado.tiposSeleccionados) {
                estado.tiposSeleccionados - tipo
            } else {
                estado.tiposSeleccionados + tipo
            }
            estado.copy(tiposSeleccionados = tipos, errorFormulario = null)
        }
    }

    fun cambiarPersonalAdicional(delta: Int) {
        _uiState.update {
            it.copy(
                personalAdicional = (it.personalAdicional + delta).coerceIn(1, 100),
                errorFormulario = null,
            )
        }
    }

    fun seleccionarPrioridad(prioridad: String) {
        _uiState.update { it.copy(prioridad = prioridad) }
    }

    fun cambiarMensaje(valor: String) {
        _uiState.update { it.copy(mensaje = valor.take(500), errorFormulario = null) }
    }

    fun enviarSolicitud() {
        val estado = _uiState.value
        if (estado.enviando) return
        val emergencia = estado.emergenciaSeleccionada
        if (emergencia == null) {
            _uiState.update { it.copy(errorFormulario = "Selecciona la emergencia a atender") }
            return
        }
        if (estado.tiposSeleccionados.isEmpty()) {
            _uiState.update { it.copy(errorFormulario = "Selecciona al menos un tipo de apoyo") }
            return
        }
        // Defensa extra: el selector ya solo muestra reportes propios, pero si
        // por un evento en vivo el reporte pasó a otro operador, no se envía.
        val miId = estado.operadorId
        val responsableId = emergencia.responsable?.id
        if (miId != null && responsableId != null && responsableId != miId) {
            _uiState.update {
                it.copy(
                    errorFormulario = "Ese reporte lo está atendiendo otro operador. " +
                        "Elige uno de tus reportes en atención.",
                )
            }
            return
        }

        val solicitud = NuevoApoyo(
            solicitudId = emergencia.id,
            tiposApoyo = estado.tiposSeleccionados.toList(),
            personalAdicional = estado.personalAdicional.coerceIn(1, 100),
            prioridad = estado.prioridad,
            mensaje = estado.mensaje.trim(),
        )

        viewModelScope.launch {
            _uiState.update { it.copy(enviando = true, errorFormulario = null) }
            recursosRepository.pedirApoyo(solicitud).fold(
                onSuccess = {
                    _uiState.update { actual ->
                        actual.copy(
                            enviando = false,
                            tiposSeleccionados = emptySet(),
                            personalAdicional = 1,
                            mensaje = "",
                            mensajeExito = "Solicitud de apoyo enviada.",
                        )
                    }
                    cargarApoyos()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            enviando = false,
                            errorFormulario = mensajeErrorFormulario(error),
                        )
                    }
                },
            )
        }
    }

    fun cambiarPersonasApoyo(apoyo: Apoyo, delta: Int) {
        _uiState.update { estado ->
            val max = apoyo.faltan.coerceAtLeast(1)
            val actual = (estado.personasPorApoyo[apoyo.id] ?: 1) + delta
            estado.copy(
                personasPorApoyo = estado.personasPorApoyo +
                    (apoyo.id to actual.coerceIn(1, max)),
            )
        }
    }

    fun sumarme(apoyo: Apoyo) {
        if (_uiState.value.accionApoyoId != null) return
        val personas = _uiState.value.personasPara(apoyo)
        viewModelScope.launch {
            _uiState.update { it.copy(accionApoyoId = apoyo.id, errorAccion = null) }
            recursosRepository.sumarme(apoyo.id, personas).fold(
                onSuccess = { actualizado ->
                    _uiState.update { estado ->
                        estado.copy(
                            apoyos = estado.apoyos.map {
                                if (it.id == actualizado.id) actualizado else it
                            },
                            accionApoyoId = null,
                            mensajeExito = "Te sumaste al apoyo con $personas persona(s).",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            accionApoyoId = null,
                            errorAccion = mensajeErrorApoyo(error),
                        )
                    }
                    val http = error as? SentirError.Http
                    if (http?.codigo in setOf(
                            "APOYO_CUBIERTO",
                            "YA_ACEPTADO",
                            "APOYO_CANCELADO",
                            "UNIDAD_NO_DISPONIBLE",
                        )
                    ) {
                        cargarApoyos()
                    }
                },
            )
        }
    }

    fun cancelarApoyo(apoyo: Apoyo) {
        if (_uiState.value.accionApoyoId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(accionApoyoId = apoyo.id, errorAccion = null) }
            recursosRepository.cancelarApoyo(apoyo.id).fold(
                onSuccess = {
                    _uiState.update { estado ->
                        estado.copy(
                            apoyos = estado.apoyos.filterNot { it.id == apoyo.id },
                            accionApoyoId = null,
                            mensajeExito = "Pedido de apoyo cancelado.",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            accionApoyoId = null,
                            errorAccion = mensajeErrorApoyo(error),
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

    private fun mensajeErrorFormulario(error: Throwable): String {
        val http = error as? SentirError.Http ?: return error.message
            ?: "No fue posible enviar la solicitud"
        return when (http.codigo) {
            "NO_ES_RESPONSABLE" -> "Solo el operador responsable puede pedir apoyo para esta emergencia."
            "SOLICITUD_NO_EN_ATENCION" -> "El reporte ya fue cerrado."
            "DATOS_INVALIDOS" -> http.primerProblema() ?: "Revisa los datos del formulario."
            else -> http.msg
        }
    }

    private fun mensajeErrorApoyo(error: Throwable): String {
        val http = error as? SentirError.Http ?: return error.message
            ?: "No fue posible completar la acción"
        return when (http.codigo) {
            "APOYO_CUBIERTO" -> "Esta solicitud de apoyo ya está cubierta en su totalidad."
            "YA_ACEPTADO" -> "Ya te sumaste a este pedido."
            "APOYO_CANCELADO" -> "Quien pidió el apoyo lo canceló."
            "ES_EL_SOLICITANTE" -> "No puedes sumarte a tu propio pedido."
            "NO_ES_SOLICITANTE" -> "Solo quien pidió el apoyo puede cancelarlo."
            "SOLICITUD_NO_EN_ATENCION" -> "El reporte ya fue cerrado."
            "UNIDAD_NO_DISPONIBLE" -> "Alguna unidad enviada ya no está disponible; vuelve a intentar."
            else -> http.msg
        }
    }
}
