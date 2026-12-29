package nl.runflow.app

import nl.runflow.app.ble.MiBandHeartRateManager
import nl.runflow.app.model.HeartRateZone
import nl.runflow.app.model.RunSession
import nl.runflow.app.model.TrackPoint
import nl.runflow.app.stats.RunStatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunFlowCoreTest {

    @Test
    fun parseBleHeartRate_uint8Format() {
        // Flag 0x00 (UINT8), HR = 148 bpm
        val payload = byteArrayOf(0x00, 148.toByte())
        assertEquals(148, MiBandHeartRateManager.parseHeartRateBpm(payload))
    }

    @Test
    fun parseBleHeartRate_uint16Format() {
        // Flag 0x01 (UINT16 little-endian), HR = 172 (0x00AC)
        val payload = byteArrayOf(0x01, 0xAC.toByte(), 0x00)
        assertEquals(172, MiBandHeartRateManager.parseHeartRateBpm(payload))
    }

    @Test
    fun parseBleHeartRate_invalidPayloadReturnsNull() {
        assertNull(MiBandHeartRateManager.parseHeartRateBpm(byteArrayOf(0x00)))
        assertNull(MiBandHeartRateManager.parseHeartRateBpm(byteArrayOf(0x01, 0x50)))
    }

    @Test
    fun heartRateZones_calculatedFromMaxHr() {
        val maxHr = 200
        assertEquals(HeartRateZone.ZONE_1, HeartRateZone.fromBpm(110, maxHr))
        assertEquals(HeartRateZone.ZONE_2, HeartRateZone.fromBpm(130, maxHr))
        assertEquals(HeartRateZone.ZONE_3, HeartRateZone.fromBpm(150, maxHr))
        assertEquals(HeartRateZone.ZONE_4, HeartRateZone.fromBpm(170, maxHr))
        assertEquals(HeartRateZone.ZONE_5, HeartRateZone.fromBpm(185, maxHr))
    }

    @Test
    fun haversineDistance_roughlyOneKilometer() {
        // ~0.009 graden noorderbreedte ≈ 1000 meter
        val meters = RunStatsCalculator.haversineMeters(52.0900, 5.1200, 52.0990, 5.1200)
        assertTrue("Expected ~1000m, got $meters", meters in 980.0..1020.0)
    }

    @Test
    fun personalRecords_extractsFastest1kAndLongestRun() {
        val points = (0..20).map { i ->
            TrackPoint(
                latitude = 52.09 + i * 0.001,
                longitude = 5.12,
                timestampMillis = 1_000_000L + i * 30_000L,
                elapsedSeconds = i * 30L,
                distanceMeters = i * 100.0, // 2000m in 600s -> 300s per km (5:00/km)
                speedMps = 3.33f,
                heartRateBpm = 150
            )
        }
        val run = RunSession(
            id = 1L,
            title = "Testloop",
            startedAtMillis = 1_000_000L,
            finishedAtMillis = 1_600_000L,
            durationSeconds = 600L,
            distanceMeters = 2000.0,
            avgPaceSecondsPerKm = 300.0,
            avgHeartRateBpm = 150,
            maxHeartRateBpm = 158,
            caloriesKcal = 155,
            trackPoints = points
        )
        val prs = RunStatsCalculator.calculatePersonalRecords(listOf(run))
        assertNotNull(prs.fastest1Km)
        assertEquals("05:00", prs.fastest1Km?.valueFormatted)
        assertNull(prs.fastest5Km)
        assertEquals("2,00 km", prs.longestRun?.valueFormatted)
    }
}
