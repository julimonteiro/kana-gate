package dev.jcmonteiro.kanagate.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupTest {
    private val data = mapOf("learn" to """{"k":1}""", "kumon" to """{"w":{}}""", "settings" to "{}")

    private fun rejects(text: String): BackupException =
        try { Backup.parse(text); fail("devia recusar: $text"); throw IllegalStateException() } catch (e: BackupException) { e }

    @Test fun exportThenParseGivesTheSameData() =
        assertEquals(data, Backup.parse(Backup.export(data, "2026-12-31")))

    @Test fun exportNamesTheAppAndTheDay() {
        val text = Backup.export(data, "2026-12-31")
        assertTrue(text.contains("kana-gate"))
        assertTrue(text.contains("2026-12-31"))
    }

    @Test fun anEmptyBackupIsValid() = assertEquals(emptyMap<String, String>(), Backup.parse(Backup.export(emptyMap(), "2026-12-31")))

    @Test fun textThatIsNotJsonIsRefused() { rejects("isso não é json"); rejects("") }

    @Test fun aFileFromAnotherAppIsRefused() { rejects("""{"app":"outro","format":1,"data":{}}""") }

    @Test fun aNewerFormatIsRefusedInsteadOfBeingHalfRead() { rejects("""{"app":"kana-gate","format":99,"data":{}}""") }

    @Test fun valuesThatAreNotTextAreRefused() { rejects("""{"app":"kana-gate","format":1,"data":{"learn":5}}""") }

    @Test fun missingDataIsRefused() { rejects("""{"app":"kana-gate","format":1}""") }

    @Test fun replaceAllDropsKeysThatAreNotInTheBackup() {
        val kv = MapKeyValueStore()
        kv.put("learn", "old"); kv.put("lastDay", "x")
        kv.replaceAll(mapOf("learn" to "new"))
        assertEquals("new", kv.get("learn"))
        assertEquals(null, kv.get("lastDay"))
        assertEquals(mapOf("learn" to "new"), kv.all())
    }
}
