package nl.runflow.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.runflow.app.model.UserProfile

class UserPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    fun current(): UserProfile = _profile.value

    fun update(transform: (UserProfile) -> UserProfile) {
        val updated = transform(_profile.value)
        saveProfile(updated)
        _profile.value = updated
    }

    fun saveBand(address: String, name: String) {
        update { it.copy(savedBandAddress = address, savedBandName = name) }
    }

    fun clearSavedBand() {
        update { it.copy(savedBandAddress = null, savedBandName = null) }
    }

    private fun loadProfile(): UserProfile {
        return UserProfile(
            name = prefs.getString(KEY_NAME, "Hardloper") ?: "Hardloper",
            age = prefs.getInt(KEY_AGE, 30),
            useCustomMaxHr = prefs.getBoolean(KEY_USE_CUSTOM_MAX_HR, false),
            customMaxHr = prefs.getInt(KEY_CUSTOM_MAX_HR, 190),
            weightKg = prefs.getFloat(KEY_WEIGHT_KG, 75f),
            weeklyGoalKm = prefs.getFloat(KEY_WEEKLY_GOAL_KM, 20f),
            audioCoachEnabled = prefs.getBoolean(KEY_AUDIO_COACH, true),
            audioCoachIntervalKm = prefs.getInt(KEY_AUDIO_INTERVAL_KM, 1).coerceIn(1, 5),
            hrZoneAlertEnabled = prefs.getBoolean(KEY_HR_ZONE_ALERT, false),
            targetHrZoneNumber = prefs.getInt(KEY_TARGET_HR_ZONE, 2).coerceIn(1, 5),
            savedBandAddress = prefs.getString(KEY_BAND_ADDRESS, null),
            savedBandName = prefs.getString(KEY_BAND_NAME, null)
        )
    }

    private fun saveProfile(p: UserProfile) {
        prefs.edit()
            .putString(KEY_NAME, p.name)
            .putInt(KEY_AGE, p.age)
            .putBoolean(KEY_USE_CUSTOM_MAX_HR, p.useCustomMaxHr)
            .putInt(KEY_CUSTOM_MAX_HR, p.customMaxHr)
            .putFloat(KEY_WEIGHT_KG, p.weightKg)
            .putFloat(KEY_WEEKLY_GOAL_KM, p.weeklyGoalKm)
            .putBoolean(KEY_AUDIO_COACH, p.audioCoachEnabled)
            .putInt(KEY_AUDIO_INTERVAL_KM, p.audioCoachIntervalKm)
            .putBoolean(KEY_HR_ZONE_ALERT, p.hrZoneAlertEnabled)
            .putInt(KEY_TARGET_HR_ZONE, p.targetHrZoneNumber)
            .putString(KEY_BAND_ADDRESS, p.savedBandAddress)
            .putString(KEY_BAND_NAME, p.savedBandName)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "runflow_prefs"
        private const val KEY_NAME = "name"
        private const val KEY_AGE = "age"
        private const val KEY_USE_CUSTOM_MAX_HR = "use_custom_max_hr"
        private const val KEY_CUSTOM_MAX_HR = "custom_max_hr"
        private const val KEY_WEIGHT_KG = "weight_kg"
        private const val KEY_WEEKLY_GOAL_KM = "weekly_goal_km"
        private const val KEY_AUDIO_COACH = "audio_coach_enabled"
        private const val KEY_AUDIO_INTERVAL_KM = "audio_coach_interval_km"
        private const val KEY_HR_ZONE_ALERT = "hr_zone_alert_enabled"
        private const val KEY_TARGET_HR_ZONE = "target_hr_zone"
        private const val KEY_BAND_ADDRESS = "saved_band_address"
        private const val KEY_BAND_NAME = "saved_band_name"
    }
}
