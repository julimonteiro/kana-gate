package dev.jcmonteiro.kanagate.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class StringsParityTest {
    private val en = loadStrings("values")
    private val pt = loadStrings("values-pt")

    @Test
    fun sameKeys() = assertEquals(en.keys, pt.keys)

    @Test
    fun samePlaceholders() {
        val placeholder = Regex("""%(\d+\$)?[a-zA-Z]""")
        fun of(strings: Map<String, String>) = strings.mapValues { (_, v) -> placeholder.findAll(v).map { it.value }.sorted().toList() }
        assertEquals(of(en), of(pt))
    }

    @Test
    fun noEmptyText() = assertEquals(emptySet<String>(), (en.filterValues { it.isBlank() } + pt.filterValues { it.isBlank() }).keys)
}
