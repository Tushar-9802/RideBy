package com.hnesslink.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.hnesslink.util.Logger
import java.util.Locale

/** Speaks short menu names with the phone's own voice, lowering music while it talks. */
class MenuSpeaker(private val context: Context) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .build()
    private var tts: TextToSpeech? = null
    private var ready = false
    private var waiting: String? = null

    @Volatile
    private var latest = 0

    fun say(text: String) {
        // Never talk over a ringing or active call.
        if (audio.mode != AudioManager.MODE_NORMAL) return
        if (ready) speak(text) else start(text)
    }

    private fun start(text: String) {
        waiting = text
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            if (status != TextToSpeech.SUCCESS) {
                Logger.error("Menu voice could not start.")
                shutdown()
                return@TextToSpeech
            }
            tts?.apply {
                language = Locale("en", "IN")
                setAudioAttributes(attributes)
                setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) = Unit
                    override fun onDone(id: String?) = release(id)
                    override fun onStop(id: String?, interrupted: Boolean) = release(id)

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) = release(id)
                })
            }
            ready = true
            waiting?.let(::speak)
            waiting = null
        }
    }

    private fun speak(text: String) {
        audio.requestAudioFocus(focus)
        val id = ++latest
        val queued = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id.toString())
        if (queued != TextToSpeech.SUCCESS) {
            Logger.error("Menu voice failed.")
            release(id.toString())
        }
    }

    /** Only the newest phrase gives music its volume back, so fast presses do not make it pump. */
    private fun release(id: String?) {
        if (id == latest.toString()) audio.abandonAudioFocusRequest(focus)
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
        ready = false
        waiting = null
        audio.abandonAudioFocusRequest(focus)
    }
}
