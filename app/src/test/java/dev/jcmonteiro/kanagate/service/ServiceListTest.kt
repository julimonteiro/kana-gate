package dev.jcmonteiro.kanagate.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceListTest {
    private val pkg = "dev.jcmonteiro.kanagate"

    @Test fun shortFormNameCountsAsEnabled() =
        assertTrue(ServiceList.contains("$pkg/.service.GateService", pkg))

    @Test fun fullFormNameCountsAsEnabled() =
        assertTrue(ServiceList.contains("$pkg/$pkg.service.GateService", pkg))

    @Test fun findsItAmongOtherServices() =
        assertTrue(ServiceList.contains("com.a/.X:$pkg/.service.GateService:com.b/.Y", pkg))

    @Test fun otherPackagesDoNotCount() =
        assertFalse(ServiceList.contains("com.a/.X:${pkg}x/.Y", pkg))

    @Test fun nullOrEmptyIsDisabled() {
        assertFalse(ServiceList.contains(null, pkg))
        assertFalse(ServiceList.contains("", pkg))
    }
}
