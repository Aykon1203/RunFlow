package nl.runflow.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import nl.runflow.app.model.HeartRateZone
import nl.runflow.app.util.Formatters
import java.util.Locale
import java.util.UUID

class DutchAudioCoach(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var tts: TextToSpeech? = null
    private var isReady = false

    private val focusRequest: AudioFocusRequest = AudioFocusRequest.Builder(
        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
    )
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        .setAcceptsDelayedFocusGain(false)
        .build()

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val nl = Locale("nl", "NL")
                val res = tts?.setLanguage(nl)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.getDefault()
                }
                tts?.setSpeechRate(1.02f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        abandonFocus()
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        abandonFocus()
                    }
                })
                isReady = true
            }
        }
    }

    fun speak(message: String) {
        if (!isReady) return
        requestFocus()
        tts?.speak(message, TextToSpeech.QUEUE_ADD, null, UUID.randomUUID().toString())
    }

    fun announceRunStarted() {
        speak("Training gestart. Veel succes!")
    }

    fun announcePaused() {
        speak("Training gepauzeerd.")
    }

    fun announceResumed() {
        speak("Training hervat.")
    }

    fun announceKilometerSplit(
        kilometer: Int,
        totalDurationSeconds: Long,
        splitPaceSecondsPerKm: Double,
        heartRateBpm: Int?,
        zone: HeartRateZone?
    ) {
        val sb = StringBuilder()
        sb.append("Kilometer $kilometer voltooid. ")
        sb.append("Totale tijd: ${Formatters.formatDurationSpokenDutch(totalDurationSeconds)}. ")
        sb.append("Laatste kilometer in ${Formatters.formatPaceSpokenDutch(splitPaceSecondsPerKm)}. ")
        if (heartRateBpm != null && zone != null) {
            sb.append("Hartslag: $heartRateBpm slagen per minuut, zone ${zone.number}, ${zone.title}.")
        }
        speak(sb.toString())
    }

    fun announceHeartRateZoneWarning(
        tooHigh: Boolean,
        currentBpm: Int,
        targetZone: HeartRateZone
    ) {
        val msg = if (tooHigh) {
            "Let op, je hartslag is te hoog voor zone ${targetZone.number}: $currentBpm slagen per minuut. Neem iets gas terug."
        } else {
            "Je hartslag is onder zone ${targetZone.number}: $currentBpm slagen per minuut. Je mag iets versnellen."
        }
        speak(msg)
    }

    fun announceRunFinished(distanceMeters: Double, durationSeconds: Long) {
        val kmFormatted = Formatters.formatDistanceKm(distanceMeters).replace(",", " komma ")
        speak(
            "Training opgeslagen. Je liep $kmFormatted kilometer in " +
                "${Formatters.formatDurationSpokenDutch(durationSeconds)}. Goed gedaan!"
        )
    }

    private fun requestFocus() {
        try {
            audioManager.requestAudioFocus(focusRequest)
        } catch (_: Exception) {
        }
    }

    private fun abandonFocus() {
        try {
            audioManager.abandonAudioFocusRequest(focusRequest)
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        abandonFocus()
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
