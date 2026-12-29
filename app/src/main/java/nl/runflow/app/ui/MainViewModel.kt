package nl.runflow.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import nl.runflow.app.RunFlowApp
import nl.runflow.app.audio.DutchAudioCoach
import nl.runflow.app.model.BandConnectionState
import nl.runflow.app.model.LiveRunState
import nl.runflow.app.model.PersonalRecords
import nl.runflow.app.model.RunSession
import nl.runflow.app.model.ScannedBandDevice
import nl.runflow.app.model.UserProfile
import nl.runflow.app.model.WeeklyStats
import nl.runflow.app.stats.RunStatsCalculator
import nl.runflow.app.tracking.RunTrackingService

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as RunFlowApp
    private var previewAudioCoach: DutchAudioCoach? = null

    val profile: StateFlow<UserProfile> = app.userPreferences.profile
    val bandState: StateFlow<BandConnectionState> = app.bandManager.connectionState
    val scannedDevices: StateFlow<List<ScannedBandDevice>> = app.bandManager.scannedDevices
    val liveRun: StateFlow<LiveRunState> = app.runStateHolder.liveState
    val runs: StateFlow<List<RunSession>> = app.runRepository.runs
    val savedRunEvents = app.runStateHolder.savedRunEvents

    val weeklyStats: StateFlow<WeeklyStats> = combine(runs, profile) { allRuns, user ->
        RunStatsCalculator.calculateWeeklyStats(allRuns, user.weeklyGoalKm)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeeklyStats())

    val personalRecords: StateFlow<PersonalRecords> = runs.map { allRuns ->
        RunStatsCalculator.calculatePersonalRecords(allRuns)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PersonalRecords())

    init {
        viewModelScope.launch {
            app.runRepository.refreshRuns()
        }
    }

    fun updateProfile(transform: (UserProfile) -> UserProfile) {
        app.userPreferences.update(transform)
    }

    fun startBandScan() = app.bandManager.startScan()
    fun stopBandScan() = app.bandManager.stopScan()
    fun connectBand(device: ScannedBandDevice) = app.bandManager.connect(device.address, device.name)
    fun disconnectBand() = app.bandManager.disconnect()

    fun startRun() = RunTrackingService.sendCommand(app, RunTrackingService.ACTION_START)
    fun pauseRun() = RunTrackingService.sendCommand(app, RunTrackingService.ACTION_PAUSE)
    fun resumeRun() = RunTrackingService.sendCommand(app, RunTrackingService.ACTION_RESUME)
    fun stopAndSaveRun() = RunTrackingService.sendCommand(app, RunTrackingService.ACTION_STOP_AND_SAVE)
    fun discardRun() = RunTrackingService.sendCommand(app, RunTrackingService.ACTION_DISCARD)

    fun deleteRun(runId: Long) {
        viewModelScope.launch {
            app.runRepository.deleteRun(runId)
        }
    }

    fun testAudioCoach() {
        val coach = previewAudioCoach ?: DutchAudioCoach(app).also { previewAudioCoach = it }
        viewModelScope.launch {
            // Geef TTS eventueel kort tijd bij eerste initialisatie
            kotlinx.coroutines.delay(250L)
            coach.speak("Hallo! Dit is jouw Nederlandse RunFlow audio-coach. Kilometer 1 voltooid in vijf minuten twintig, hartslag 144 slagen per minuut.")
        }
    }

    override fun onCleared() {
        previewAudioCoach?.shutdown()
        previewAudioCoach = null
        super.onCleared()
    }
}
