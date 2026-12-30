package dev.jcmonteiro.kanagate.content

import java.util.Locale

/** Idiomas do conteúdo. O app segue o idioma do celular; o que não for português cai em inglês. */
enum class Lang {
    EN, PT;

    companion object {
        fun of(locale: Locale): Lang = if (locale.language == "pt") PT else EN
    }
}
