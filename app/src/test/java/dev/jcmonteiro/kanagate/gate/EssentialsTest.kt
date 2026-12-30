package dev.jcmonteiro.kanagate.gate

import org.junit.Assert.assertTrue
import org.junit.Test

class EssentialsTest {
    @Test
    fun transientSystemDialogsDoNotCountAsLeavingAnApp() {
        assertTrue("android" in Essentials.TRANSIENT_SYSTEM)
        assertTrue("com.google.android.permissioncontroller" in Essentials.TRANSIENT_SYSTEM)
        assertTrue("com.android.permissioncontroller" in Essentials.TRANSIENT_SYSTEM)
        assertTrue("com.google.android.gms" in Essentials.TRANSIENT_SYSTEM)
    }
}
