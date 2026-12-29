package nl.runflow.app

import android.app.Application
import nl.runflow.app.ble.MiBandHeartRateManager
import nl.runflow.app.data.RunRepository
import nl.runflow.app.data.UserPreferences
import nl.runflow.app.tracking.RunSessionStateHolder
import org.osmdroid.config.Configuration
import java.io.File

class RunFlowApp : Application() {
    lateinit var userPreferences: UserPreferences
        private set
    lateinit var runRepository: RunRepository
        private set
    lateinit var bandManager: MiBandHeartRateManager
        private set
    lateinit var runStateHolder: RunSessionStateHolder
        private set

    override fun onCreate() {
        super.onCreate()

        // Configureer OpenStreetMap (osmdroid) zonder API-key
        val osmConfig = Configuration.getInstance()
        osmConfig.userAgentValue = "$packageName/${BuildConfig.VERSION_NAME}"
        osmConfig.osmdroidBasePath = File(cacheDir, "osmdroid")
        osmConfig.osmdroidTileCache = File(cacheDir, "osmdroid/tiles")

        userPreferences = UserPreferences(this)
        runRepository = RunRepository(this)
        bandManager = MiBandHeartRateManager(this, userPreferences)
        runStateHolder = RunSessionStateHolder()
    }
}
