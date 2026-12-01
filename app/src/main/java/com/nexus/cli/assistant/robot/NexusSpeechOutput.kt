package com.nexus.cli.assistant.robot

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

/** Android TTS output with word-range callbacks for approximate mouth animation. */
class NexusSpeechOutput(
    context: Context,
    private val onStarted: () -> Unit = {},
    private val onFinished: () -> Unit = {},
    private val onFailed: () -> Unit = {},
    private val onMouthFrame: (LipSyncEngine.MouthFrame) -> Unit = {}
) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var engine: TextToSpeech? = null
    private var ready = false
    private var pendingText: String? = null
    private var activeText: String = ""

    init {
        engine = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        val tts = engine ?: return
        if (status != TextToSpeech.SUCCESS) {
            onFailed()
            return
        }
        val result = tts.setLanguage(Locale("id", "ID"))
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US)
        }
        tts.setSpeechRate(1.0f)
        ready = true
        pendingText?.also {
            pendingText = null
            speak(it)
        }
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (!ready) {
            pendingText = clean
            return
        }
        activeText = clean
        val id = "nexus-${UUID.randomUUID()}"
        engine?.speak(clean, TextToSpeech.QUEUE_FLUSH, Bundle(), id)
    }

    fun stop() {
        pendingText = null
        engine?.stop()
        onMouthFrame(LipSyncEngine.MouthFrame(0f, LipSyncEngine.Viseme.REST))
    }

    fun shutdown() {
        stop()
        engine?.shutdown()
        engine = null
        ready = false
    }

    init {
        engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = onStarted()

            override fun onDone(utteranceId: String?) {
                onMouthFrame(LipSyncEngine.MouthFrame(0f, LipSyncEngine.Viseme.REST))
                onFinished()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = onFailed()

            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                val from = start.coerceIn(0, activeText.length)
                val to = end.coerceIn(from, activeText.length)
                val segment = activeText.substring(from, to)
                val phoneme = segment.firstOrNull { it.lowercaseChar() in "aeiou" || it.lowercaseChar() in "bmpfvltdn" }
                if (phoneme != null) onMouthFrame(LipSyncEngine.fromPhoneme(phoneme.toString()))
            }
        })
    }
}
