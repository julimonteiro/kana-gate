package dev.jcmonteiro.kanagate.ui.kumon

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.AndroidViewModel
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.kumon.KumonLang
import dev.jcmonteiro.kanagate.kumon.KumonRuntime
import dev.jcmonteiro.kanagate.kumon.KumonSession
import dev.jcmonteiro.kanagate.learn.LearnRuntime
import dev.jcmonteiro.kanagate.ui.theme.KanaGateTheme

/** Guarda a sessão: girar a tela não recomeça nada. */
class KumonViewModel(app: Application) : AndroidViewModel(app) {
    var session by mutableStateOf(create())
        private set

    /** Nulo enquanto a voz carrega ou quando o aparelho não tem voz japonesa offline. */
    var speak by mutableStateOf<((String) -> Unit)?>(null)
        private set
    private var speaker: dev.jcmonteiro.kanagate.ui.learn.Speaker? = null

    init {
        speaker = dev.jcmonteiro.kanagate.ui.learn.Speaker(app) { speak = it }
    }

    override fun onCleared() { speaker?.shutdown() }

    fun again() { session = create() }

    private fun create(): KumonSession {
        val app = getApplication<Application>()
        val lang = if (app.getString(R.string.content_lang) == "pt") KumonLang.PT else KumonLang.EN
        val progress = KumonRuntime.progress(app)
        return KumonSession(progress, lang, LearnRuntime.dailyGoal).also { it.begin() }
    }
}

/** Uma sessão do trilho Kumon. Cada resposta é salva na hora; sair não pede confirmação. */
class KumonActivity : ComponentActivity() {
    private val model: KumonViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KanaGateTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    KumonApp(model.session, model.speak, onAgain = model::again, onClose = ::finish)
                }
            }
        }
    }

    companion object {
        fun intent(context: Context): Intent =
            Intent(context, KumonActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
