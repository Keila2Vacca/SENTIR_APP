package co.edu.ufpso.sentir.data.repository

import co.edu.ufpso.sentir.data.model.StoredSession
import co.edu.ufpso.sentir.data.network.SecureSessionStore
import co.edu.ufpso.sentir.data.network.TokenHolder
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionManager(
    private val store: SecureSessionStore,
    private val tokenHolder: TokenHolder,
) {
    private val _session = MutableStateFlow<StoredSession?>(null)
    val session: StateFlow<StoredSession?> = _session.asStateFlow()

    private val _restored = MutableStateFlow(false)
    val restored: StateFlow<Boolean> = _restored.asStateFlow()

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpired = _sessionExpired.asSharedFlow()

    suspend fun restore() {
        val stored = try {
            store.read()
        } catch (_: Exception) {
            null
        }
        _session.value = stored
        tokenHolder.set(stored?.token)
        _restored.value = true
    }

    suspend fun save(session: StoredSession) {
        store.write(session)
        _session.value = session
        tokenHolder.set(session.token)
    }

    suspend fun clear() {
        _session.value = null
        tokenHolder.clear()
        store.clear()
    }

    suspend fun cerrarSesion() {
        try {
            clear()
        } finally {
            _sessionExpired.emit(Unit)
        }
    }

    suspend fun onUnauthorized() {
        clear()
        _sessionExpired.emit(Unit)
    }
}
