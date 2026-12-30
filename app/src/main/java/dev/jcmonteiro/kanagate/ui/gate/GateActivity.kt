package dev.jcmonteiro.kanagate.ui.gate

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.content.Lang
import dev.jcmonteiro.kanagate.gate.GateRuntime
import dev.jcmonteiro.kanagate.gate.GateSession
import dev.jcmonteiro.kanagate.quiz.Texts
import dev.jcmonteiro.kanagate.service.GateService
import java.util.Locale

class GateActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var speak by mutableStateOf<((String) -> Unit)?>(null)
    private lateinit var session: GateSession

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        GateRuntime.init(this)
        val pkg = intent.getStringExtra(EXTRA_PACKAGE)
        if (pkg == null) { finish(); return }

        val lang = Lang.of(Locale(getString(R.string.content_lang)))
        val appLabel = runCatching { packageManager.getApplicationInfo(pkg, 0).loadLabel(packageManager).toString() }.getOrNull()
        session = GateSession(
            GateRuntime.engine, GateRuntime.settingsStore.load(), GateRuntime.progressStore, GateRuntime.clock,
            onPassed = { GateRuntime.policy.onPassed(pkg); finish() },
            onSkipped = { GateRuntime.policy.onPassed(pkg); finish() },
            onDismissed = {
                GateRuntime.policy.onGateDismissed(pkg)
                startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                finish()
            },
            texts = Texts.of(lang),
            skippable = pkg in GateRuntime.settingsStore.load().skipApps,
        )
        session.begin()

        // Voltar nunca revela o app por baixo: vai para a Home.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = session.dismiss()
        })

        tts = TextToSpeech(this) { status ->
            val engine = tts
            if (status == TextToSpeech.SUCCESS && engine != null &&
                engine.isLanguageAvailable(Locale.JAPANESE) >= TextToSpeech.LANG_AVAILABLE
            ) {
                engine.language = Locale.JAPANESE
                engine.setSpeechRate(0.8f)
                speak = { text -> engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kanagate") }
            }
        }
        setContent { GateApp(session, lang, appLabel, speak) }
    }

    override fun onResume() {
        super.onResume()
        Log.i(GateService.TAG, "quiz visível t=${SystemClock.elapsedRealtime()}")
    }

    override fun onStop() {
        super.onStop()
        // Home, recentes ou tela apagada: o quiz não fica pendurado nem libera o app.
        if (!isFinishing && !isChangingConfigurations && ::session.isInitialized) session.dismiss()
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }

    companion object { const val EXTRA_PACKAGE = "package" }
}
