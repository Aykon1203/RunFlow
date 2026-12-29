package nl.runflow.app.stats

import nl.runflow.app.model.HeartRateZone
import nl.runflow.app.model.PersonalRecordEntry
import nl.runflow.app.model.PersonalRecords
import nl.runflow.app.model.RunSession
import nl.runflow.app.model.TrackPoint
import nl.runflow.app.model.WeeklyStats
import nl.runflow.app.util.Formatters
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object RunStatsCalculator {

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun estimateCalories(distanceMeters: Double, weightKg: Float): Int {
        val km = (distanceMeters / 1000.0).coerceAtLeast(0.0)
        return (km * weightKg.coerceIn(35f, 180f) * 1.036).roundToInt()
    }

    fun calculateWeeklyStats(runs: List<RunSession>, weeklyGoalKm: Float): WeeklyStats {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val endOfWeek = startOfWeek.plusDays(6)

        val dailyMeters = DoubleArray(7)
        var totalMeters = 0.0
        var totalDuration = 0L
        var count = 0

        for (run in runs) {
            val runDate = Instant.ofEpochMilli(run.startedAtMillis).atZone(zone).toLocalDate()
            if (!runDate.isBefore(startOfWeek) && !runDate.isAfter(endOfWeek)) {
                val dayIndex = (runDate.dayOfWeek.value - 1).coerceIn(0, 6)
                dailyMeters[dayIndex] += run.distanceMeters
                totalMeters += run.distanceMeters
                totalDuration += run.durationSeconds
                count++
            }
        }

        return WeeklyStats(
            totalDistanceMeters = totalMeters,
            totalDurationSeconds = totalDuration,
            runCount = count,
            goalKm = weeklyGoalKm,
            dailyKm = dailyMeters.map { (it / 1000.0).toFloat() }
        )
    }

    fun calculatePersonalRecords(runs: List<RunSession>): PersonalRecords {
        var best1KmSec: Double? = null
        var best1KmRun: RunSession? = null

        var best5KmSec: Double? = null
        var best5KmRun: RunSession? = null

        var best10KmSec: Double? = null
        var best10KmRun: RunSession? = null

        var longestRun: RunSession? = null

        for (run in runs) {
            if (run.distanceMeters > (longestRun?.distanceMeters ?: 0.0)) {
                longestRun = run
            }

            // 1 km PR: gebruik snelste rolling 1 km of snelste kilometer-split
            val seg1k = fastestSegmentSeconds(run.trackPoints, 1000.0)
                ?: run.splits.minOfOrNull { it.durationSeconds.toDouble() }
                ?: if (run.distanceMeters >= 1000.0 && run.durationSeconds > 0L) {
                    run.durationSeconds.toDouble() * (1000.0 / run.distanceMeters)
                } else null

            if (seg1k != null && seg1k >= 120.0 && (best1KmSec == null || seg1k < best1KmSec)) {
                best1KmSec = seg1k
                best1KmRun = run
            }

            // 5 km PR
            if (run.distanceMeters >= 5000.0) {
                val seg5k = fastestSegmentSeconds(run.trackPoints, 5000.0)
                    ?: (run.durationSeconds.toDouble() * (5000.0 / run.distanceMeters))
                if (seg5k >= 600.0 && (best5KmSec == null || seg5k < best5KmSec)) {
                    best5KmSec = seg5k
                    best5KmRun = run
                }
            }

            // 10 km PR
            if (run.distanceMeters >= 10000.0) {
                val seg10k = fastestSegmentSeconds(run.trackPoints, 10000.0)
                    ?: (run.durationSeconds.toDouble() * (10000.0 / run.distanceMeters))
                if (seg10k >= 1200.0 && (best10KmSec == null || seg10k < best10KmSec)) {
                    best10KmSec = seg10k
                    best10KmRun = run
                }
            }
        }

        return PersonalRecords(
            fastest1Km = if (best1KmSec != null && best1KmRun != null) {
                PersonalRecordEntry(
                    label = "Snelste 1 km",
                    valueFormatted = Formatters.formatDuration(best1KmSec.roundToInt().toLong()),
                    runId = best1KmRun.id,
                    achievedAtMillis = best1KmRun.startedAtMillis
                )
            } else null,
            fastest5Km = if (best5KmSec != null && best5KmRun != null) {
                PersonalRecordEntry(
                    label = "Snelste 5 km",
                    valueFormatted = Formatters.formatDuration(best5KmSec.roundToInt().toLong()),
                    runId = best5KmRun.id,
                    achievedAtMillis = best5KmRun.startedAtMillis
                )
            } else null,
            fastest10Km = if (best10KmSec != null && best10KmRun != null) {
                PersonalRecordEntry(
                    label = "Snelste 10 km",
                    valueFormatted = Formatters.formatDuration(best10KmSec.roundToInt().toLong()),
                    runId = best10KmRun.id,
                    achievedAtMillis = best10KmRun.startedAtMillis
                )
            } else null,
            longestRun = longestRun?.let {
                PersonalRecordEntry(
                    label = "Langste afstand",
                    valueFormatted = "${Formatters.formatDistanceKm(it.distanceMeters)} km",
                    runId = it.id,
                    achievedAtMillis = it.startedAtMillis
                )
            }
        )
    }

    /**
     * Sliding-window berekening over trackpoints voor de snelste aaneengesloten afstand.
     */
    fun fastestSegmentSeconds(points: List<TrackPoint>, targetMeters: Double): Double? {
        if (points.size < 2) return null
        var bestSeconds: Double? = null
        var left = 0
        for (right in 1 until points.size) {
            while (left < right && points[right].distanceMeters - points[left].distanceMeters >= targetMeters) {
                val distDiff = points[right].distanceMeters - points[left].distanceMeters
                val timeDiff = (points[right].elapsedSeconds - points[left].elapsedSeconds).toDouble()
                if (distDiff > 0 && timeDiff > 0) {
                    val normalized = timeDiff * (targetMeters / distDiff)
                    if (bestSeconds == null || normalized < bestSeconds) {
                        bestSeconds = normalized
                    }
                }
                left++
            }
        }
        return bestSeconds
    }

    fun calculateZoneDistributionSeconds(
        points: List<TrackPoint>,
        maxHr: Int
    ): Map<HeartRateZone, Long> {
        val result = HeartRateZone.entries.associateWith { 0L }.toMutableMap()
        if (points.size < 2) return result

        for (i in 1 until points.size) {
            val hr = points[i].heartRateBpm ?: continue
            val dt = (points[i].elapsedSeconds - points[i - 1].elapsedSeconds).coerceIn(1L, 30L)
            val zone = HeartRateZone.fromBpm(hr, maxHr)
            result[zone] = (result[zone] ?: 0L) + dt
        }
        return result
    }
}
