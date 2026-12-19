package app.lingotranslate.core

import app.lingotranslate.core.model.Language
import app.lingotranslate.core.util.LanguageDetector
import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageDetectorTest {
    private val detector = LanguageDetector()

    @Test
    fun detectsChinese() {
        assertEquals(Language.ZH, detector.detect("知识就是力量"))
        assertEquals(Language.ZH, detector.detect("我正在准备考试。"))
    }

    @Test
    fun detectsJapaneseByKana() {
        assertEquals(Language.JA, detector.detect("日本語を勉強しています"))
        assertEquals(Language.JA, detector.detect("こんにちは"))
    }

    @Test
    fun detectsKoreanByHangul() {
        assertEquals(Language.KO, detector.detect("안녕하세요"))
    }

    @Test
    fun detectsRussianByCyrillic() {
        assertEquals(Language.RU, detector.detect("Привет, как дела?"))
    }

    @Test
    fun detectsEnglishByDefaultAndStopWords() {
        assertEquals(Language.EN, detector.detect("Hello, how are you today?"))
        assertEquals(Language.EN, detector.detect("abandon"))
    }

    @Test
    fun detectsEuropeanLanguagesByDiacriticsAndStopWords() {
        assertEquals(Language.ES, detector.detect("¿Dónde está la biblioteca?"))
        assertEquals(Language.FR, detector.detect("Bonjour, comment allez-vous aujourd'hui ?"))
        assertEquals(Language.DE, detector.detect("Guten Morgen, wie geht es Ihnen?"))
    }

    @Test
    fun fallsBackToEnglishForDigitsOrSymbols() {
        assertEquals(Language.EN, detector.detect("12345 !!!"))
        assertEquals(Language.EN, detector.detect(""))
    }
}
