package app.lingotranslate.core.util

import app.lingotranslate.core.model.Mastery
import app.lingotranslate.core.model.VocabularyEntry

/**
 * Builds a UTF-8 CSV that doubles as an Anki-friendly export.
 *
 * The first three columns follow Anki's default note fields (`Front,Back,Tags`) so the file can be
 * imported with the default mapping. Extra columns keep the full record for backup / re-import.
 * Tags are space separated because that is how Anki splits its Tags field.
 */
object CsvExporter {

    const val HEADER = "Front,Back,Tags,Word,Phonetic,PartOfSpeech,Meaning,Example,ExampleTranslation,Mastery"
    private const val BOM = "\uFEFF"
    private val WHITESPACE = Regex("\\s+")

    fun exportVocabulary(entries: List<VocabularyEntry>, includeBom: Boolean = false): String {
        val builder = StringBuilder()
        if (includeBom) builder.append(BOM)
        builder.append(HEADER).append('\n')
        for (entry in entries) {
            val fields = listOf(
                ankiFront(entry),
                ankiBack(entry),
                ankiTags(entry),
                entry.word.trim(),
                entry.phonetic.trim(),
                entry.partOfSpeech.trim(),
                entry.meaning.trim(),
                entry.example.trim(),
                entry.exampleTranslation.trim(),
                Mastery.fromLevel(entry.mastery).name.lowercase()
            )
            builder.append(fields.joinToString(",") { escape(it) }).append('\n')
        }
        return builder.toString()
    }

    fun ankiFront(entry: VocabularyEntry): String {
        val word = entry.word.trim()
        val phonetic = entry.phonetic.trim()
        return if (phonetic.isBlank()) word else "$word $phonetic"
    }

    fun ankiBack(entry: VocabularyEntry): String = buildString {
        append(entry.meaning.trim())
        if (entry.example.isNotBlank()) {
            append("\n例句：").append(entry.example.trim())
        }
        if (entry.exampleTranslation.isNotBlank()) {
            append("\n译文：").append(entry.exampleTranslation.trim())
        }
    }

    fun ankiTags(entry: VocabularyEntry): String {
        val tags = linkedSetOf<String>()
        entry.tags.forEach { raw -> sanitizeTag(raw)?.let { tags.add(it) } }
        entry.examTags.forEach { raw -> sanitizeTag(raw)?.let { tags.add("exam::$it") } }
        tags.add("mastery::" + Mastery.fromLevel(entry.mastery).name.lowercase())
        return tags.joinToString(" ")
    }

    fun escape(field: String): String {
        val needsQuoting = field.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuoting) return field
        return "\"" + field.replace("\"", "\"\"") + "\""
    }

    private fun sanitizeTag(raw: String): String? {
        val cleaned = raw.trim().replace(WHITESPACE, "_").replace(",", "_")
        return cleaned.takeIf { it.isNotBlank() }
    }
}
