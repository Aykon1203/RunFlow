package nl.runflow.app.tracking

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import nl.runflow.app.MainActivity
import nl.runflow.app.R
import nl.runflow.app.RunFlowApp
import nl.runflow.app.audio.DutchAudioCoach
import nl.runflow.app.model.HeartRateZone
import nl.runflow.app.model.KilometerSplit
import nl.runflow.app.model.LiveRunState
import nl.runflow.app.model.RunPhase
import nl.runflow.app.model.RunSession
import nl.runflow.app.model.TrackPoint
import nl.runflow.app.stats.RunStatsCalculator
import nl.runflow.app.util.Formatters

class RunTrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var app: RunFlowApp
    private lateinit var locationManager: LocationManager
    private lateinit var audioCoach: DutchAudioCoach
    private var wakeLock: PowerManager.WakeLock? = null

    private var timerJob: Job? = null
    private var phase: RunPhase = RunPhase.IDLE
    private var startedAtMillis: Long = 0L
    private var elapsedSeconds: Long = 0L
    private var totalDistanceMeters: Double = 0.0

    private val trackPoints = mutableListOf<TrackPoint>()
    private val splits = mutableListOf<KilometerSplit>()
    private val allHrSamples = mutableListOf<Int>()
    private val currentSplitHrSamples = mutableListOf<Int>()

    private var lastLocation: Location? = null
    private var lastSplitElapsedSeconds: Long = 0L
    private var completedKilometers: Int = 0
    private var lastGpsAccuracy: Float? = null
    private var hasGpsFix: Boolean = false

    // Hartslagzone-waarschuwing state
    private var outsideTargetZoneSeconds: Int = 0
    private var lastZoneAlertMillis: Long = 0L
    private var activeZoneAlertText: String? = null

    override fun onCreate() {
        super.onCreate()
        app = application as RunFlowApp
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        audioCoach = DutchAudioCoach(this)
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startRun()
            ACTION_PAUSE -> pauseRun()
            ACTION_RESUME -> resumeRun()
            ACTION_STOP_AND_SAVE -> stopAndSaveRun()
            ACTION_DISCARD -> discardRun()
        }
        return START_STICKY
    }

    private fun startRun() {
        if (phase != RunPhase.IDLE) return

        acquireWakeLock()
        startAsForeground()

        // Probeer automatisch te verbinden met de laatst opgeslagen Mi Smart Band
        app.bandManager.connectToSavedBandIfAvailable()

        phase = RunPhase.RUNNING
        startedAtMillis = System.currentTimeMillis()
        elapsedSeconds = 0L
        totalDistanceMeters = 0.0
        trackPoints.clear()
        splits.clear()
        allHrSamples.clear()
        currentSplitHrSamples.clear()
        lastLocation = null
        lastSplitElapsedSeconds = 0L
        completedKilometers = 0
        outsideTargetZoneSeconds = 0
        lastZoneAlertMillis = 0L
        activeZoneAlertText = null
        hasGpsFix = false
        lastGpsAccuracy = null

        startLocationUpdates()
        startTicker()
        publishLiveState()
        updateNotification()

        if (app.userPreferences.current().audioCoachEnabled) {
            audioCoach.announceRunStarted()
        }
    }

    private fun pauseRun() {
        if (phase != RunPhase.RUNNING) return
        phase = RunPhase.PAUSED
        lastLocation = null // Voorkom rechte sprong bij hervatten
        activeZoneAlertText = null
        publishLiveState()
        updateNotification()
        if (app.userPreferences.current().audioCoachEnabled) {
            audioCoach.announcePaused()
        }
    }

    private fun resumeRun() {
        if (phase != RunPhase.PAUSED) return
        phase = RunPhase.RUNNING
        lastLocation = null
        publishLiveState()
        updateNotification()
        if (app.userPreferences.current().audioCoachEnabled) {
            audioCoach.announceResumed()
        }
    }

    private fun stopAndSaveRun() {
        if (phase == RunPhase.IDLE) {
            stopTrackingAndSelf()
            return
        }

        val profile = app.userPreferences.current()
        val finishedAt = System.currentTimeMillis()
        val avgPace = if (totalDistanceMeters >= 50.0 && elapsedSeconds > 0L) {
            elapsedSeconds.toDouble() / (totalDistanceMeters / 1000.0)
        } else 0.0
        val avgHr = if (allHrSamples.isNotEmpty()) allHrSamples.average().toInt() else null
        val maxHr = allHrSamples.maxOrNull()
        val calories = RunStatsCalculator.estimateCalories(totalDistanceMeters, profile.weightKg)

        val session = RunSession(
            title = Formatters.defaultRunTitle(startedAtMillis),
            startedAtMillis = startedAtMillis,
            finishedAtMillis = finishedAt,
            durationSeconds = elapsedSeconds,
            distanceMeters = totalDistanceMeters,
            avgPaceSecondsPerKm = avgPace,
            avgHeartRateBpm = avgHr,
            maxHeartRateBpm = maxHr,
            caloriesKcal = calories,
            trackPoints = trackPoints.toList(),
            splits = splits.toList()
        )

        if (profile.audioCoachEnabled) {
            audioCoach.announceRunFinished(totalDistanceMeters, elapsedSeconds)
        }

        val savedDistance = totalDistanceMeters
        val savedDuration = elapsedSeconds

        phase = RunPhase.IDLE
        stopLocationUpdates()
        timerJob?.cancel()
        app.runStateHolder.reset()

        serviceScope.launch {
            if (savedDuration >= 3L || savedDistance >= 10.0) {
                val id = app.runRepository.saveRun(session)
                app.runStateHolder.emitSavedRun(id)
            }
            // Geef audio-coach kort de tijd om de slotzin uit te spreken
            delay(2_500L)
            stopTrackingAndSelf()
        }
    }

    private fun discardRun() {
        phase = RunPhase.IDLE
        stopLocationUpdates()
        timerJob?.cancel()
        app.runStateHolder.reset()
        stopTrackingAndSelf()
    }

    private fun stopTrackingAndSelf() {
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (true) {
                delay(1_000L)
                if (phase == RunPhase.RUNNING) {
                    elapsedSeconds++
                    val liveHr = getFreshHeartRate()
                    if (liveHr != null) {
                        allHrSamples += liveHr
                        currentSplitHrSamples += liveHr
                        evaluateHeartRateZoneAlert(liveHr)
                    } else {
                        outsideTargetZoneSeconds = 0
                        activeZoneAlertText = null
                    }
                    publishLiveState()
                    updateNotification()
                }
            }
        }
    }

    private fun getFreshHeartRate(): Int? {
        val band = app.bandManager.connectionState.value
        val bpm = band.heartRateBpm ?: return null
        val age = System.currentTimeMillis() - band.lastUpdatedMillis
        return if (age <= 15_000L) bpm else null
    }

    private fun evaluateHeartRateZoneAlert(currentBpm: Int) {
        val profile = app.userPreferences.current()
        if (!profile.hrZoneAlertEnabled) {
            outsideTargetZoneSeconds = 0
            activeZoneAlertText = null
            return
        }

        val targetZone = profile.targetHrZone
        val currentZone = HeartRateZone.fromBpm(currentBpm, profile.effectiveMaxHr)

        if (currentZone.number == targetZone.number) {
            outsideTargetZoneSeconds = 0
            activeZoneAlertText = null
            return
        }

        val tooHigh = currentZone.number > targetZone.number
        activeZoneAlertText = if (tooHigh) {
            "Hartslag te hoog voor ${targetZone.label} (${targetZone.title})"
        } else {
            "Hartslag onder ${targetZone.label} (${targetZone.title})"
        }

        outsideTargetZoneSeconds++
        val now = System.currentTimeMillis()
        if (outsideTargetZoneSeconds >= 10 && now - lastZoneAlertMillis >= 45_000L) {
            lastZoneAlertMillis = now
            vibrateAlert(tooHigh)
            if (profile.audioCoachEnabled) {
                audioCoach.announceHeartRateZoneWarning(tooHigh, currentBpm, targetZone)
            }
        }
    }

    private fun vibrateAlert(tooHigh: Boolean) {
        val pattern = if (tooHigh) longArrayOf(0, 220, 120, 220) else longArrayOf(0, 180)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            }
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1_000L,
                    1.5f,
                    locationListener
                )
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    5_000L,
                    5f,
                    locationListener
                )
            }
        } catch (_: SecurityException) {
        }
    }

    private fun stopLocationUpdates() {
        try {
            locationManager.removeUpdates(locationListener)
        } catch (_: Exception) {
        }
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            lastGpsAccuracy = location.accuracy
            // Negeer zeer onnauwkeurige punten
            if (location.accuracy > 35f && hasGpsFix) return
            if (location.provider == LocationManager.NETWORK_PROVIDER && hasGpsFix) return

            if (location.provider == LocationManager.GPS_PROVIDER) {
                hasGpsFix = true
            }

            if (phase != RunPhase.RUNNING) {
                publishLiveState()
                return
            }

            val prev = lastLocation
            if (prev != null) {
                val deltaMeters = RunStatsCalculator.haversineMeters(
                    prev.latitude, prev.longitude,
                    location.latitude, location.longitude
                )
                val dtSec = ((location.time - prev.time) / 1000.0).coerceAtLeast(0.5)
                val impliedSpeed = deltaMeters / dtSec

                // Filter GPS-sprongen (> 14 m/s ~ 50 km/u) en micro-drift bij stilstand
                if (impliedSpeed > 14.0) return
                if (deltaMeters < 1.8 && (!location.hasSpeed() || location.speed < 0.45f)) {
                    publishLiveState()
                    return
                }
                totalDistanceMeters += deltaMeters
            }

            lastLocation = location
            val liveHr = getFreshHeartRate()

            trackPoints += TrackPoint(
                latitude = location.latitude,
                longitude = location.longitude,
                timestampMillis = System.currentTimeMillis(),
                elapsedSeconds = elapsedSeconds,
                distanceMeters = totalDistanceMeters,
                speedMps = if (location.hasSpeed()) location.speed else 0f,
                heartRateBpm = liveHr
            )

            checkCompletedKilometer(liveHr)
            publishLiveState()
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }

    private fun checkCompletedKilometer(liveHr: Int?) {
        val reachedKm = (totalDistanceMeters / 1000.0).toInt()
        if (reachedKm > completedKilometers) {
            val profile = app.userPreferences.current()
            while (completedKilometers < reachedKm) {
                completedKilometers++
                val splitDuration = (elapsedSeconds - lastSplitElapsedSeconds).coerceAtLeast(1L)
                lastSplitElapsedSeconds = elapsedSeconds
                val splitAvgHr = if (currentSplitHrSamples.isNotEmpty()) {
                    currentSplitHrSamples.average().toInt()
                } else liveHr
                currentSplitHrSamples.clear()

                val split = KilometerSplit(
                    kilometerNumber = completedKilometers,
                    durationSeconds = splitDuration,
                    paceSecondsPerKm = splitDuration.toDouble(),
                    avgHeartRateBpm = splitAvgHr
                )
                splits += split

                if (profile.audioCoachEnabled &&
                    completedKilometers % profile.audioCoachIntervalKm.coerceAtLeast(1) == 0
                ) {
                    val zone = liveHr?.let { HeartRateZone.fromBpm(it, profile.effectiveMaxHr) }
                    audioCoach.announceKilometerSplit(
                        kilometer = completedKilometers,
                        totalDurationSeconds = elapsedSeconds,
                        splitPaceSecondsPerKm = split.paceSecondsPerKm,
                        heartRateBpm = liveHr,
                        zone = zone
                    )
                }
            }
        }
    }

    private fun computeCurrentPaceSecondsPerKm(): Double {
        if (trackPoints.size < 2) return 0.0
        val latest = trackPoints.last()
        // Kijk ~20 seconden terug voor stabiel huidig tempo
        val windowStart = trackPoints.lastOrNull { latest.elapsedSeconds - it.elapsedSeconds >= 18L }
            ?: trackPoints.first()
        val dist = latest.distanceMeters - windowStart.distanceMeters
        val time = (latest.elapsedSeconds - windowStart.elapsedSeconds).toDouble()
        if (dist < 15.0 || time <= 0.0) return 0.0
        return time / (dist / 1000.0)
    }

    private fun publishLiveState() {
        val profile = app.userPreferences.current()
        val avgPace = if (totalDistanceMeters >= 30.0 && elapsedSeconds > 0L) {
            elapsedSeconds.toDouble() / (totalDistanceMeters / 1000.0)
        } else 0.0
        val currentHr = getFreshHeartRate()
        val avgHr = if (allHrSamples.isNotEmpty()) allHrSamples.average().toInt() else null
        val maxHr = allHrSamples.maxOrNull()

        app.runStateHolder.update(
            LiveRunState(
                phase = phase,
                startedAtMillis = startedAtMillis,
                elapsedSeconds = elapsedSeconds,
                distanceMeters = totalDistanceMeters,
                currentPaceSecondsPerKm = computeCurrentPaceSecondsPerKm(),
                avgPaceSecondsPerKm = avgPace,
                currentHeartRateBpm = currentHr,
                avgHeartRateBpm = avgHr,
                maxHeartRateBpm = maxHr,
                caloriesKcal = RunStatsCalculator.estimateCalories(totalDistanceMeters, profile.weightKg),
                gpsAccuracyMeters = lastGpsAccuracy,
                hasGpsFix = hasGpsFix,
                trackPoints = trackPoints.toList(),
                splits = splits.toList(),
                activeZoneAlertMessage = activeZoneAlertText
            )
        )
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "RunFlow actieve training",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Houdt GPS en Mi Smart Band-hartslag actief tijdens het hardlopen"
            setShowBadge(false)
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (phase == RunPhase.PAUSED) ACTION_RESUME else ACTION_PAUSE
        val toggleLabel = if (phase == RunPhase.PAUSED) "Hervatten" else "Pauzeren"
        val toggleIntent = Intent(this, RunTrackingService::class.java).apply {
            action = toggleAction
        }
        val togglePending = PendingIntent.getService(
            this, 1, toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val hrPart = getFreshHeartRate()?.let { " · $it bpm" } ?: ""
        val statusPrefix = if (phase == RunPhase.PAUSED) "Gepauzeerd · " else ""
        val text = "$statusPrefix${Formatters.formatDuration(elapsedSeconds)} · " +
            "${Formatters.formatDistanceKm(totalDistanceMeters)} km$hrPart"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("RunFlow — Training actief")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setContentIntent(contentPending)
            .addAction(0, toggleLabel, togglePending)
            .build()
    }

    private fun startAsForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } catch (_: SecurityException) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RunFlow::TrackingWakeLock").apply {
            acquire(4 * 60 * 60 * 1000L) // max 4 uur
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    override fun onDestroy() {
        stopLocationUpdates()
        timerJob?.cancel()
        audioCoach.shutdown()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "runflow_tracking_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "nl.runflow.app.action.START"
        const val ACTION_PAUSE = "nl.runflow.app.action.PAUSE"
        const val ACTION_RESUME = "nl.runflow.app.action.RESUME"
        const val ACTION_STOP_AND_SAVE = "nl.runflow.app.action.STOP_AND_SAVE"
        const val ACTION_DISCARD = "nl.runflow.app.action.DISCARD"

        fun sendCommand(context: Context, action: String) {
            val intent = Intent(context, RunTrackingService::class.java).apply {
                this.action = action
            }
            if (action == ACTION_START) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
