package dev.jcmonteiro.kanagate.ui.learn

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.content.Lang
import dev.jcmonteiro.kanagate.gate.GateRuntime
import dev.jcmonteiro.kanagate.learn.CourseOverview
import dev.jcmonteiro.kanagate.learn.LearnRepository
import dev.jcmonteiro.kanagate.learn.LearnRuntime
import dev.jcmonteiro.kanagate.learn.session.PlacementSession
import dev.jcmonteiro.kanagate.learn.session.StudySession
import java.util.Locale
import dev.jcmonteiro.kanagate.learn.SessionType
import dev.jcmonteiro.kanagate.learn.StudyController

/** Único acesso da interface ao curso (Início, Configurações e sessão). */
internal fun learnRepository(context: Context): LearnRepository {
    GateRuntime.init(context)
    LearnRuntime.init(context)
    return LearnRuntime.repository
}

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

    fun overview(): CourseOverview =
        learnRepository(getApplication()).overview(GateRuntime.settingsStore.load().scriptMode)

    private fun create(type: SessionType, canListen: Boolean): StudyController {
        val app = getApplication<Application>()
        val repository = learnRepository(app)
        val settings = GateRuntime.settingsStore.load()
        val mode = settings.scriptMode
        val lang = Lang.of(Locale(app.getString(R.string.content_lang)))
        return if (type == SessionType.PLACEMENT) PlacementSession(repository, mode, lang)
        else StudySession(
            repository, type, mode, lang, canListen,
            goal = LearnRuntime.dailyGoal, goalTarget = settings.dailyGoal,
        )
    }

    override fun onCleared() {
        speaker?.shutdown()
    }
}
