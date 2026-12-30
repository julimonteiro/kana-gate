package dev.jcmonteiro.kanagate.ui

import dev.jcmonteiro.kanagate.ui.settings.AppInfo
import dev.jcmonteiro.kanagate.ui.settings.filterPickable
import org.junit.Assert.assertEquals
import org.junit.Test

class AppPickerTest {
    private val self = "dev.jcmonteiro.kanagate"

    @Test
    fun removesEssentialsAndSelf() {
        val all = listOf(AppInfo("com.a", "A"), AppInfo(self, "Kana Gate"), AppInfo("com.dialer", "Telefone"))
        assertEquals(listOf(AppInfo("com.a", "A")), filterPickable(all, setOf("com.dialer"), self))
    }

    @Test
    fun sortsByLabelIgnoringCase() {
        val all = listOf(AppInfo("p.c", "charlie"), AppInfo("p.a", "Alpha"), AppInfo("p.b", "bravo"))
        assertEquals(listOf("p.a", "p.b", "p.c"), filterPickable(all, emptySet(), self).map { it.pkg })
    }

    @Test
    fun keepsDuplicatesOnce() {
        val all = listOf(AppInfo("com.a", "A"), AppInfo("com.a", "A"), AppInfo("com.b", "B"))
        assertEquals(listOf("com.a", "com.b"), filterPickable(all, emptySet(), self).map { it.pkg })
    }
}
