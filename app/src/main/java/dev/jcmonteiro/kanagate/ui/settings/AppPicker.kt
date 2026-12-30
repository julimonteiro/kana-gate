package dev.jcmonteiro.kanagate.ui.settings

data class AppInfo(val pkg: String, val label: String)

fun filterPickable(all: List<AppInfo>, neverGate: Set<String>, self: String): List<AppInfo> =
    all.filter { it.pkg != self && it.pkg !in neverGate }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
