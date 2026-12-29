package nl.runflow.app.model

enum class HeartRateZone(
    val number: Int,
    val label: String,
    val title: String,
    val minFraction: Double,
    val maxFraction: Double,
    val colorLong: Long
) {
    ZONE_1(1, "Z1", "Herstel", 0.50, 0.60, 0xFF64B5F6),
    ZONE_2(2, "Z2", "Duur", 0.60, 0.70, 0xFF00E676),
    ZONE_3(3, "Z3", "Aeroob", 0.70, 0.80, 0xFFFFD600),
    ZONE_4(4, "Z4", "Drempel", 0.80, 0.90, 0xFFFF9100),
    ZONE_5(5, "Z5", "Maximaal", 0.90, 1.00, 0xFFFF1744);

    fun bpmRange(maxHr: Int): IntRange {
        val safeMax = maxHr.coerceIn(120, 220)
        val low = if (this == ZONE_1) 0 else (safeMax * minFraction).toInt()
        val high = if (this == ZONE_5) 250 else (safeMax * maxFraction).toInt() - 1
        return low..high
    }

    fun displayBpmRange(maxHr: Int): String {
        val safeMax = maxHr.coerceIn(120, 220)
        val low = (safeMax * minFraction).toInt()
        val high = (safeMax * maxFraction).toInt()
        return when (this) {
            ZONE_1 -> "< $high bpm"
            ZONE_5 -> "≥ $low bpm"
            else -> "$low–$high bpm"
        }
    }

    companion object {
        fun fromBpm(bpm: Int, maxHr: Int): HeartRateZone {
            val safeMax = maxHr.coerceIn(120, 220).toDouble()
            val ratio = bpm / safeMax
            return when {
                ratio < 0.60 -> ZONE_1
                ratio < 0.70 -> ZONE_2
                ratio < 0.80 -> ZONE_3
                ratio < 0.90 -> ZONE_4
                else -> ZONE_5
            }
        }

        fun fromNumber(number: Int): HeartRateZone? = entries.firstOrNull { it.number == number }
    }
}

data class TrackPoint(
    val latitude: Double,
    val longitude: Double,
    val timestampMillis: Long,
    val elapsedSeconds: Long,
    val distanceMeters: Double,
    val speedMps: Float,
    val heartRateBpm: Int?
)

data class KilometerSplit(
    val kilometerNumber: Int,
    val durationSeconds: Long,
    val paceSecondsPerKm: Double,
    val avgHeartRateBpm: Int?
)

data class RunSession(
    val id: Long = 0L,
    val title: String,
    val startedAtMillis: Long,
    val finishedAtMillis: Long,
    val durationSeconds: Long,
    val distanceMeters: Double,
    val avgPaceSecondsPerKm: Double,
    val avgHeartRateBpm: Int?,
    val maxHeartRateBpm: Int?,
    val caloriesKcal: Int,
    val trackPoints: List<TrackPoint> = emptyList(),
    val splits: List<KilometerSplit> = emptyList()
)

data class UserProfile(
    val name: String = "Hardloper",
    val age: Int = 30,
    val useCustomMaxHr: Boolean = false,
    val customMaxHr: Int = 190,
    val weightKg: Float = 75f,
    val weeklyGoalKm: Float = 20f,
    val audioCoachEnabled: Boolean = true,
    val audioCoachIntervalKm: Int = 1,
    val hrZoneAlertEnabled: Boolean = false,
    val targetHrZoneNumber: Int = 2,
    val savedBandAddress: String? = null,
    val savedBandName: String? = null
) {
    val effectiveMaxHr: Int
        get() = if (useCustomMaxHr) {
            customMaxHr.coerceIn(130, 220)
        } else {
            (220 - age.coerceIn(12, 95)).coerceIn(130, 210)
        }

    val targetHrZone: HeartRateZone
        get() = HeartRateZone.fromNumber(targetHrZoneNumber) ?: HeartRateZone.ZONE_2
}

enum class BandConnectionStatus {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    ERROR
}

data class ScannedBandDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val isBonded: Boolean,
    val isLikelyMiBand: Boolean
)

data class BandConnectionState(
    val status: BandConnectionStatus = BandConnectionStatus.DISCONNECTED,
    val deviceName: String? = null,
    val deviceAddress: String? = null,
    val heartRateBpm: Int? = null,
    val batteryPercent: Int? = null,
    val lastUpdatedMillis: Long = 0L,
    val statusMessage: String = "Niet verbonden"
)

enum class RunPhase {
    IDLE,
    RUNNING,
    PAUSED
}

data class LiveRunState(
    val phase: RunPhase = RunPhase.IDLE,
    val startedAtMillis: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val currentPaceSecondsPerKm: Double = 0.0,
    val avgPaceSecondsPerKm: Double = 0.0,
    val currentHeartRateBpm: Int? = null,
    val avgHeartRateBpm: Int? = null,
    val maxHeartRateBpm: Int? = null,
    val caloriesKcal: Int = 0,
    val gpsAccuracyMeters: Float? = null,
    val hasGpsFix: Boolean = false,
    val trackPoints: List<TrackPoint> = emptyList(),
    val splits: List<KilometerSplit> = emptyList(),
    val activeZoneAlertMessage: String? = null
)

data class PersonalRecordEntry(
    val label: String,
    val valueFormatted: String,
    val runId: Long,
    val achievedAtMillis: Long
)

data class PersonalRecords(
    val fastest1Km: PersonalRecordEntry? = null,
    val fastest5Km: PersonalRecordEntry? = null,
    val fastest10Km: PersonalRecordEntry? = null,
    val longestRun: PersonalRecordEntry? = null
)

data class WeeklyStats(
    val totalDistanceMeters: Double = 0.0,
    val totalDurationSeconds: Long = 0L,
    val runCount: Int = 0,
    val goalKm: Float = 20f,
    val dailyKm: List<Float> = List(7) { 0f } // Ma..Zo
) {
    val totalKm: Double get() = totalDistanceMeters / 1000.0
    val progress: Float
        get() = if (goalKm > 0f) (totalKm.toFloat() / goalKm).coerceIn(0f, 1f) else 0f
}
