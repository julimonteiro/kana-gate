package dev.jcmonteiro.kanagate.service

/** Lê a lista de serviços de acessibilidade do sistema, nas formas curta (`pkg/.Classe`) e longa. */
object ServiceList {
    fun contains(enabledServices: String?, packageName: String): Boolean =
        enabledServices.orEmpty().split(':').any { it.substringBefore('/') == packageName }
}
