package dev.jcmonteiro.kanagate.data

const val MAX_SCORE = 5

data class Stats(val mastered: Int, val seenWords: Int)

interface ProgressStore {
    fun score(id: String): Int
    fun setScore(id: String, value: Int)
    fun seenWords(): Set<String>
    fun markWordSeen(text: String)
    fun lastGateDay(): String?
    fun setLastGateDay(day: String)
    fun skipsOn(day: String): Int
    fun addSkip(day: String)
    fun stats(): Stats
}

class InMemoryProgressStore : ProgressStore {
    private val scores = mutableMapOf<String, Int>()
    private val seen = linkedSetOf<String>()
    private val skips = mutableMapOf<String, Int>()
    private var lastDay: String? = null

    override fun score(id: String) = scores[id] ?: 0
    override fun setScore(id: String, value: Int) { scores[id] = value }
    override fun seenWords(): Set<String> = seen.toSet()
    override fun markWordSeen(text: String) { seen.add(text) }
    override fun lastGateDay() = lastDay
    override fun setLastGateDay(day: String) { lastDay = day }
    override fun skipsOn(day: String) = skips[day] ?: 0
    override fun addSkip(day: String) { skips[day] = skipsOn(day) + 1 }
    override fun stats() = Stats(
        mastered = scores.count { it.value >= MAX_SCORE },
        seenWords = seen.size,
    )
}
