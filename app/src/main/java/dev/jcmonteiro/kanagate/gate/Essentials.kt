package dev.jcmonteiro.kanagate.gate

import android.content.Intent
import android.content.pm.PackageManager

object Essentials {
    /** Devolve (ignored, neverGate). */
    fun resolve(pm: PackageManager, selfPackage: String): Pair<Set<String>, Set<String>> {
        val ignored = mutableSetOf("com.android.systemui", selfPackage)
        pm.queryIntentServices(Intent("android.view.InputMethod"), 0)
            .forEach { it.serviceInfo?.packageName?.let(ignored::add) }

        val never = mutableSetOf("com.android.settings", "com.android.emergency")
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        pm.queryIntentActivities(home, 0).forEach { never.add(it.activityInfo.packageName) }
        val dial = Intent(Intent.ACTION_DIAL)
        pm.queryIntentActivities(dial, 0).forEach { never.add(it.activityInfo.packageName) }
        return ignored to never
    }
}
