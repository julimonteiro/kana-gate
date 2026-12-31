package dev.jcmonteiro.kanagate.ui.learn

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import dev.jcmonteiro.kanagate.learn.LearnRepository
import dev.jcmonteiro.kanagate.learn.SessionType
import dev.jcmonteiro.kanagate.learn.StudyController

/**
 * Único acesso da interface ao curso (Início, Configurações e sessão).
 * TROCAR NA INTEGRAÇÃO: `LearnRuntime.init(context); return LearnRuntime.repository`.
 */
@Suppress("UNUSED_PARAMETER")
internal fun learnRepository(context: Context): LearnRepository = FakeLearnRepository

/** Guarda a sessão e a voz: girar a tela não recomeça nada. */
class StudyViewModel(app: Application) : AndroidViewModel(app) {
    /** Nulo enquanto a voz não respondeu. */
    var session by mutableStateOf<StudyController?>(null)
        private set
    var speak by mutableStateOf<((String) -> Unit)?>(null)
        private set
    private var speaker: Speaker? = null
    private var type = SessionType.COURSE

    /** Espera a voz (até 1 s) e abre a sessão. Sem efeito se já foi chamado. */
    fun open(type: SessionType) {
        if (speaker != null) return
        this.type = type
        speaker = Speaker(getApplication()) { voice ->
            speak = voice
            controller(type, canListen = voice != null)
        }
    }

    fun controller(type: SessionType, canListen: Boolean): StudyController =
        session ?: create(type, canListen).also { session = it; it.begin() }

    /** "Mais uma". Depois do nivelamento, o que segue é o curso. */
    fun again() {
        if (type == SessionType.PLACEMENT) type = SessionType.COURSE
        session = null
        controller(type, canListen = speak != null)
    }

    /**
     * TROCAR NA INTEGRAÇÃO: com `mode` das configurações e `Lang.of(...)` de `R.string.content_lang`, criar
     * PlacementSession(repository, mode, lang) em PLACEMENT, senão StudySession(repository, type, mode, lang, canListen).
     */
    private fun create(type: SessionType, canListen: Boolean): StudyController = FakeStudyController(type, canListen)

    override fun onCleared() {
        speaker?.shutdown()
    }
}
