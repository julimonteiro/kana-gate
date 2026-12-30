package dev.jcmonteiro.kanagate

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Test

class SmokeTest {
    @Test
    fun noInternetPermission() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertFalse(manifest.contains("android.permission.INTERNET"))
    }
}
