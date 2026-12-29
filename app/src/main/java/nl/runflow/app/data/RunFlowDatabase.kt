package nl.runflow.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class RunFlowDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE runs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                started_at INTEGER NOT NULL,
                finished_at INTEGER NOT NULL,
                duration_seconds INTEGER NOT NULL,
                distance_meters REAL NOT NULL,
                avg_pace_sec_per_km REAL NOT NULL,
                avg_hr INTEGER,
                max_hr INTEGER,
                calories_kcal INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE track_points (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                run_id INTEGER NOT NULL,
                lat REAL NOT NULL,
                lon REAL NOT NULL,
                timestamp_millis INTEGER NOT NULL,
                elapsed_seconds INTEGER NOT NULL,
                distance_meters REAL NOT NULL,
                speed_mps REAL NOT NULL,
                hr_bpm INTEGER,
                FOREIGN KEY(run_id) REFERENCES runs(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_track_points_run_id ON track_points(run_id)")

        db.execSQL(
            """
            CREATE TABLE splits (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                run_id INTEGER NOT NULL,
                km_number INTEGER NOT NULL,
                duration_seconds INTEGER NOT NULL,
                pace_sec_per_km REAL NOT NULL,
                avg_hr INTEGER,
                FOREIGN KEY(run_id) REFERENCES runs(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_splits_run_id ON splits(run_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Eerste versie (v1)
    }

    companion object {
        private const val DB_NAME = "runflow.db"
        private const val DB_VERSION = 1
    }
}
