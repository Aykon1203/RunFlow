package nl.runflow.app.data

import android.content.ContentValues
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import nl.runflow.app.model.KilometerSplit
import nl.runflow.app.model.RunSession
import nl.runflow.app.model.TrackPoint

class RunRepository(context: Context) {
    private val dbHelper = RunFlowDatabase(context.applicationContext)

    private val _runs = MutableStateFlow<List<RunSession>>(emptyList())
    val runs: StateFlow<List<RunSession>> = _runs.asStateFlow()

    suspend fun refreshRuns() {
        val loaded = withContext(Dispatchers.IO) { loadAllRunsInternal(includeTrackPoints = true) }
        _runs.value = loaded
    }

    suspend fun saveRun(session: RunSession): Long {
        val newId = withContext(Dispatchers.IO) {
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                val runValues = ContentValues().apply {
                    put("title", session.title)
                    put("started_at", session.startedAtMillis)
                    put("finished_at", session.finishedAtMillis)
                    put("duration_seconds", session.durationSeconds)
                    put("distance_meters", session.distanceMeters)
                    put("avg_pace_sec_per_km", session.avgPaceSecondsPerKm)
                    if (session.avgHeartRateBpm != null) put("avg_hr", session.avgHeartRateBpm) else putNull("avg_hr")
                    if (session.maxHeartRateBpm != null) put("max_hr", session.maxHeartRateBpm) else putNull("max_hr")
                    put("calories_kcal", session.caloriesKcal)
                }
                val runId = db.insertOrThrow("runs", null, runValues)

                for (pt in session.trackPoints) {
                    val ptValues = ContentValues().apply {
                        put("run_id", runId)
                        put("lat", pt.latitude)
                        put("lon", pt.longitude)
                        put("timestamp_millis", pt.timestampMillis)
                        put("elapsed_seconds", pt.elapsedSeconds)
                        put("distance_meters", pt.distanceMeters)
                        put("speed_mps", pt.speedMps)
                        if (pt.heartRateBpm != null) put("hr_bpm", pt.heartRateBpm) else putNull("hr_bpm")
                    }
                    db.insertOrThrow("track_points", null, ptValues)
                }

                for (split in session.splits) {
                    val spValues = ContentValues().apply {
                        put("run_id", runId)
                        put("km_number", split.kilometerNumber)
                        put("duration_seconds", split.durationSeconds)
                        put("pace_sec_per_km", split.paceSecondsPerKm)
                        if (split.avgHeartRateBpm != null) put("avg_hr", split.avgHeartRateBpm) else putNull("avg_hr")
                    }
                    db.insertOrThrow("splits", null, spValues)
                }

                db.setTransactionSuccessful()
                runId
            } finally {
                db.endTransaction()
            }
        }
        refreshRuns()
        return newId
    }

    suspend fun getRunById(runId: Long): RunSession? {
        return withContext(Dispatchers.IO) {
            val db = dbHelper.readableDatabase
            db.rawQuery(
                """
                SELECT id, title, started_at, finished_at, duration_seconds, distance_meters,
                       avg_pace_sec_per_km, avg_hr, max_hr, calories_kcal
                FROM runs WHERE id = ?
                """.trimIndent(),
                arrayOf(runId.toString())
            ).use { cursor ->
                if (!cursor.moveToFirst()) return@withContext null
                RunSession(
                    id = cursor.getLong(0),
                    title = cursor.getString(1),
                    startedAtMillis = cursor.getLong(2),
                    finishedAtMillis = cursor.getLong(3),
                    durationSeconds = cursor.getLong(4),
                    distanceMeters = cursor.getDouble(5),
                    avgPaceSecondsPerKm = cursor.getDouble(6),
                    avgHeartRateBpm = if (cursor.isNull(7)) null else cursor.getInt(7),
                    maxHeartRateBpm = if (cursor.isNull(8)) null else cursor.getInt(8),
                    caloriesKcal = cursor.getInt(9),
                    trackPoints = loadTrackPoints(db, runId),
                    splits = loadSplits(db, runId)
                )
            }
        }
    }

    suspend fun deleteRun(runId: Long) {
        withContext(Dispatchers.IO) {
            val db = dbHelper.writableDatabase
            db.delete("runs", "id = ?", arrayOf(runId.toString()))
        }
        refreshRuns()
    }

    private fun loadAllRunsInternal(includeTrackPoints: Boolean): List<RunSession> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<RunSession>()
        db.rawQuery(
            """
            SELECT id, title, started_at, finished_at, duration_seconds, distance_meters,
                   avg_pace_sec_per_km, avg_hr, max_hr, calories_kcal
            FROM runs
            ORDER BY started_at DESC
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                result += RunSession(
                    id = id,
                    title = cursor.getString(1),
                    startedAtMillis = cursor.getLong(2),
                    finishedAtMillis = cursor.getLong(3),
                    durationSeconds = cursor.getLong(4),
                    distanceMeters = cursor.getDouble(5),
                    avgPaceSecondsPerKm = cursor.getDouble(6),
                    avgHeartRateBpm = if (cursor.isNull(7)) null else cursor.getInt(7),
                    maxHeartRateBpm = if (cursor.isNull(8)) null else cursor.getInt(8),
                    caloriesKcal = cursor.getInt(9),
                    trackPoints = if (includeTrackPoints) loadTrackPoints(db, id) else emptyList(),
                    splits = loadSplits(db, id)
                )
            }
        }
        return result
    }

    private fun loadTrackPoints(db: android.database.sqlite.SQLiteDatabase, runId: Long): List<TrackPoint> {
        val points = mutableListOf<TrackPoint>()
        db.rawQuery(
            """
            SELECT lat, lon, timestamp_millis, elapsed_seconds, distance_meters, speed_mps, hr_bpm
            FROM track_points
            WHERE run_id = ?
            ORDER BY id ASC
            """.trimIndent(),
            arrayOf(runId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                points += TrackPoint(
                    latitude = c.getDouble(0),
                    longitude = c.getDouble(1),
                    timestampMillis = c.getLong(2),
                    elapsedSeconds = c.getLong(3),
                    distanceMeters = c.getDouble(4),
                    speedMps = c.getFloat(5),
                    heartRateBpm = if (c.isNull(6)) null else c.getInt(6)
                )
            }
        }
        return points
    }

    private fun loadSplits(db: android.database.sqlite.SQLiteDatabase, runId: Long): List<KilometerSplit> {
        val splits = mutableListOf<KilometerSplit>()
        db.rawQuery(
            """
            SELECT km_number, duration_seconds, pace_sec_per_km, avg_hr
            FROM splits
            WHERE run_id = ?
            ORDER BY km_number ASC
            """.trimIndent(),
            arrayOf(runId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                splits += KilometerSplit(
                    kilometerNumber = c.getInt(0),
                    durationSeconds = c.getLong(1),
                    paceSecondsPerKm = c.getDouble(2),
                    avgHeartRateBpm = if (c.isNull(3)) null else c.getInt(3)
                )
            }
        }
        return splits
    }
}
