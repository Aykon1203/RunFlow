package nl.runflow.app.tracking

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.runflow.app.model.LiveRunState

class RunSessionStateHolder {
    private val _liveState = MutableStateFlow(LiveRunState())
    val liveState: StateFlow<LiveRunState> = _liveState.asStateFlow()

    private val _savedRunEvents = MutableSharedFlow<Long>(extraBufferCapacity = 4)
    val savedRunEvents: SharedFlow<Long> = _savedRunEvents.asSharedFlow()

    fun update(state: LiveRunState) {
        _liveState.value = state
    }

    fun emitSavedRun(runId: Long) {
        _savedRunEvents.tryEmit(runId)
    }

    fun reset() {
        _liveState.value = LiveRunState()
    }
}
