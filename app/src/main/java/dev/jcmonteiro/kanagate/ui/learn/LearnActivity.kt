package dev.jcmonteiro.kanagate.ui.learn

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
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import dev.jcmonteiro.kanagate.learn.SessionType
import dev.jcmonteiro.kanagate.ui.theme.KanaGateTheme

/** Uma sessão de estudo. Cada resposta é salva na hora; por isso sair não pede confirmação. */
class LearnActivity : ComponentActivity() {
    private val model: StudyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val name = intent.getStringExtra(EXTRA_TYPE)
        model.open(SessionType.values().firstOrNull { it.name == name } ?: SessionType.COURSE)
        setContent {
            KanaGateTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val session = model.session
                    if (session == null) StudyLoading()
                    else key(session) { StudyApp(session, model.speak, model::overview, onAgain = model::again, onClose = ::finish) }
                }
            }
        }
    }

    companion object {
        private const val EXTRA_TYPE = "type"

        /** SINGLE_TOP: dois toques rápidos não abrem duas sessões. */
        fun intent(context: Context, type: SessionType): Intent =
            Intent(context, LearnActivity::class.java)
                .putExtra(EXTRA_TYPE, type.name)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
