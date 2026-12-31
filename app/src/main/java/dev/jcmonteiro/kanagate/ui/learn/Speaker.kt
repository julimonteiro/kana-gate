package dev.jcmonteiro.kanagate.ui.learn

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice

/**
 * Voz japonesa, só se for offline. Chama [onResult] uma única vez, na main thread e depois do construtor:
 * com a função de falar, ou com nulo se não houver voz ou ela não responder em 1 s.
 */
class Speaker(context: Context, onResult: (speak: ((String) -> Unit)?) -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private var pending: ((((String) -> Unit)?) -> Unit)? = onResult
    private var tts: TextToSpeech? = null

    init {
        handler.postDelayed({ finish(null) }, TIMEOUT_MS)
        // O motor pode responder ainda dentro do construtor; o post garante que `tts` já existe.
        tts = TextToSpeech(context.applicationContext) { status -> handler.post { onInit(status) } }
    }

    private fun onInit(status: Int) {
        val engine = tts ?: return
        val voice = if (status == TextToSpeech.SUCCESS) offlineJapanese(engine) else null
        if (voice == null || engine.setVoice(voice) != TextToSpeech.SUCCESS) return finish(null)
        engine.setSpeechRate(0.8f)
        finish { text -> engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "study") }
    }

    /** Alguns motores lançam exceção ou devolvem nulo em `voices`. */
    private fun offlineJapanese(engine: TextToSpeech): Voice? = runCatching {
        engine.voices.orEmpty()
            .filter {
                it.locale.language == "ja" && !it.isNetworkConnectionRequired &&
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
            }
            .maxByOrNull { it.quality }
    }.getOrNull()

    private fun finish(speak: ((String) -> Unit)?) {
        val callback = pending ?: return
        pending = null
        handler.removeCallbacksAndMessages(null)
        callback(speak)
    }

    fun shutdown() {
        pending = null
        handler.removeCallbacksAndMessages(null)
        tts?.shutdown()
        tts = null
    }

    private companion object { const val TIMEOUT_MS = 1000L }
}
