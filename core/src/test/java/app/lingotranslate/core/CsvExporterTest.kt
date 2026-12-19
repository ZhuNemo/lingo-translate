package app.lingotranslate.core

import app.lingotranslate.core.model.VocabularyEntry
import app.lingotranslate.core.util.CsvExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    private val entry = VocabularyEntry(
        id = 1,
        word = "abandon",
        phonetic = "/əˈbændən/",
        partOfSpeech = "v.",
        meaning = "放弃；抛弃",
        example = "Never abandon your dreams, even when things get \"difficult\".",
        exampleTranslation = "永远不要放弃梦想。",
        tags = listOf("高频", "写作 素材"),
        examTags = listOf("CET4", "KAOYAN"),
        mastery = 2,
        wrongCount = 1
    )

    @Test
    fun emptyListStillProducesAnkiCompatibleHeader() {
        assertEquals(CsvExporter.HEADER + "\n", CsvExporter.exportVocabulary(emptyList()))
    }

    @Test
    fun exportsAnkiFrontBackAndTagsColumns() {
        val csv = CsvExporter.exportVocabulary(listOf(entry))
        val lines = csv.trimEnd('\n').split("\n")
        assertTrue(lines[0].startsWith("Front,Back,Tags,Word,Phonetic,PartOfSpeech,Meaning,Example,ExampleTranslation,Mastery"))
        assertTrue(csv.contains("abandon /əˈbændən/"))
        assertTrue(csv.contains("放弃；抛弃"))
        assertTrue(csv.contains("mastery::familiar"))
        assertTrue(csv.contains("exam::CET4"))
        assertTrue(csv.contains("exam::KAOYAN"))
        // Tags use spaces as separators (Anki convention) and spaces inside a tag become underscores.
        assertTrue(csv.contains("高频 写作_素材 exam::CET4 exam::KAOYAN mastery::familiar"))
    }

    @Test
    fun escapesCommasQuotesAndNewlines() {
        val escaped = CsvExporter.escape("a,b\"c\nd")
        assertEquals("\"a,b\"\"c\nd\"", escaped)
        val plain = CsvExporter.escape("hello")
        assertEquals("hello", plain)

        val csv = CsvExporter.exportVocabulary(listOf(entry))
        assertTrue(csv.contains("\"放弃；抛弃\n例句：Never abandon your dreams, even when things get \"\"difficult\"\".\n译文：永远不要放弃梦想。\""))
    }

    @Test
    fun optionalBomIsPrependedForSpreadsheetApps() {
        val plain = CsvExporter.exportVocabulary(listOf(entry), includeBom = false)
        val bom = CsvExporter.exportVocabulary(listOf(entry), includeBom = true)
        assertFalse(plain.startsWith("\uFEFF"))
        assertTrue(bom.startsWith("\uFEFF"))
        assertEquals(bom.removePrefix("\uFEFF"), plain)
    }
}
