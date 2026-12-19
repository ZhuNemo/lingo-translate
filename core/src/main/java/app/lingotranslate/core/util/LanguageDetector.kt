package app.lingotranslate.core.util

import app.lingotranslate.core.model.Language
import java.util.Locale

/**
 * Lightweight, fully offline language detector.
 *
 * It intentionally favours precision on the languages LingoTranslate exposes in its picker:
 * Japanese kana, Hangul, CJK ideographs, Cyrillic and common Latin-script stop words.
 */
class LanguageDetector {

    fun detect(text: String): Language {
        val letters = text.filter { it.isLetter() }
        if (letters.isEmpty()) return Language.EN

        var kana = 0
        var hangul = 0
        var han = 0
        var cyrillic = 0
        var latin = 0
        for (ch in letters) {
            when (Character.UnicodeScript.of(ch.code)) {
                Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA -> kana++
                Character.UnicodeScript.HANGUL -> hangul++
                Character.UnicodeScript.HAN -> han++
                Character.UnicodeScript.CYRILLIC -> cyrillic++
                Character.UnicodeScript.LATIN -> latin++
                else -> Unit
            }
        }

        if (kana > 0) return Language.JA
        if (hangul > 0) return Language.KO
        if (han > 0 && han * 4 >= letters.length) return Language.ZH
        if (cyrillic > 0 && cyrillic * 2 >= latin) return Language.RU
        if (latin == 0) return if (han > 0) Language.ZH else Language.EN
        return detectLatin(text)
    }

    private fun detectLatin(text: String): Language {
        val lower = text.lowercase(Locale.ROOT)
        if (lower.any { it in "ñ¿¡" }) return Language.ES
        if (lower.any { it in "œç" }) return Language.FR
        if (lower.any { it in "ßäöü" }) return Language.DE

        val tokens = lower.split(Regex("[^\\p{L}']+")).filter { it.isNotBlank() }.toSet()
        if (tokens.isEmpty()) return Language.EN

        val scores = linkedMapOf(
            Language.EN to tokens.count { it in EN_WORDS },
            Language.ES to tokens.count { it in ES_WORDS },
            Language.FR to tokens.count { it in FR_WORDS },
            Language.DE to tokens.count { it in DE_WORDS }
        )
        val best = scores.maxByOrNull { it.value }
        return if (best != null && best.value > 0) best.key else Language.EN
    }

    private companion object {
        val EN_WORDS = setOf(
            "the", "and", "is", "are", "you", "hello", "thank", "thanks", "how", "what",
            "this", "that", "please", "good", "morning", "where", "library", "weather", "today"
        )
        val ES_WORDS = setOf(
            "el", "los", "las", "que", "por", "para", "con", "una", "es", "hola", "gracias",
            "cómo", "como", "buenos", "días", "dónde", "está", "biblioteca", "tiempo", "hoy"
        )
        val FR_WORDS = setOf(
            "le", "les", "des", "une", "est", "et", "pour", "avec", "bonjour", "merci", "je",
            "vous", "suis", "comment", "allez", "où", "est", "bibliothèque", "temps", "aujourd'hui"
        )
        val DE_WORDS = setOf(
            "der", "die", "das", "und", "ist", "ich", "nicht", "ein", "eine", "mit", "für",
            "guten", "danke", "wie", "geht", "wo", "ist", "bibliothek", "wetter", "heute"
        )
    }
}
