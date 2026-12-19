package app.lingotranslate.core.provider

import app.lingotranslate.core.dictionary.SeedData
import app.lingotranslate.core.model.DictionaryEntry
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderOutput
import app.lingotranslate.core.model.ProviderUsed
import java.util.Locale

/**
 * Offline provider backed by the bundled dictionary and phrasebook.
 *
 * 1. Exact English/Chinese word or built-in phrase -> real dictionary / phrasebook translation.
 * 2. Longer sentences -> honest "offline demo": word-by-word replacement using known entries. The
 *    result is always flagged with [ProviderOutput.isDemo] so the UI never presents it as a fluent
 *    machine translation.
 * 3. Languages other than Chinese/English are not supported offline and fail gracefully.
 */
class OfflineDictionaryProvider(
    private val dictionaryEntries: suspend () -> List<DictionaryEntry>
) : TranslationProvider {

    override val id: ProviderUsed = ProviderUsed.OFFLINE

    override suspend fun isAvailable(): Boolean = true

    suspend fun lookupEntry(text: String): DictionaryEntry? {
        val query = text.trim().trim('"', '“', '”', '「', '」').trim()
        if (query.isEmpty()) return null
        val entries = dictionaryEntries()
        entries.firstOrNull { it.word.equals(query, ignoreCase = true) }?.let { return it }
        val candidates = entries.filter { entry -> senses(entry).any { it.equals(query, ignoreCase = true) } }
        return candidates.firstOrNull { entry -> entry.definitionZh.trim().equals(query, ignoreCase = true) }
            ?: candidates.firstOrNull { entry -> senses(entry).firstOrNull()?.equals(query, ignoreCase = true) == true }
            ?: candidates.firstOrNull()
    }

    override suspend fun translate(text: String, source: Language, target: Language): ProviderOutput {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) throw TranslationException("请输入要翻译的内容", "EMPTY_INPUT")
        if (target == Language.AUTO) throw TranslationException("请选择目标语言", "INVALID_TARGET")
        if (source == target) throw TranslationException("源语言与目标语言相同，请切换语言", "SAME_LANGUAGE")
        if (target != Language.ZH && target != Language.EN) {
            throw OfflineUnavailableException("离线词典目前仅支持中文与英语互译，其他语言请配置百度翻译 API。")
        }

        val entries = dictionaryEntries()
        val directEntry = if (target == Language.ZH && source == Language.EN) {
            entries.firstOrNull { it.word.equals(trimmed, ignoreCase = true) }
        } else if (target == Language.EN && source == Language.ZH) {
            reverseLookup(trimmed, entries)
        } else null

        if (directEntry != null) {
            val translated = if (target == Language.ZH) directEntry.definitionZh else directEntry.word
            return ProviderOutput(
                translatedText = translated,
                detectedSource = source,
                dictionaryEntry = directEntry,
                note = "来自内置离线词典"
            )
        }

        phraseLookup(trimmed, source, target)?.let { phrase ->
            return ProviderOutput(
                translatedText = phrase,
                detectedSource = source,
                note = "来自内置离线短语库"
            )
        }

        val demo = when {
            source == Language.EN && target == Language.ZH -> demoToChinese(trimmed, entries)
            source == Language.ZH && target == Language.EN -> demoToEnglish(trimmed, entries)
            else -> null
        }
        if (demo != null) {
            return ProviderOutput(
                translatedText = demo.first,
                detectedSource = source,
                isDemo = true,
                note = "离线演示：基于内置词库逐词替换（命中 ${demo.second} 个词），仅供学习参考。"
            )
        }

        val hint = if (source == Language.ZH || source == Language.EN) {
            "离线词典暂未收录该内容。"
        } else {
            "离线词典暂不支持该语言方向。"
        }
        throw OfflineUnavailableException("$hint 配置百度翻译 API Key 后可翻译长句与更多语言。")
    }

    private fun reverseLookup(query: String, entries: List<DictionaryEntry>): DictionaryEntry? {
        val candidates = entries.filter { entry -> senses(entry).any { it.equals(query, ignoreCase = true) } }
        return candidates.firstOrNull { it.definitionZh.trim().equals(query, ignoreCase = true) }
            ?: candidates.firstOrNull { senses(it).firstOrNull()?.equals(query, ignoreCase = true) == true }
            ?: candidates.firstOrNull()
    }

    private fun phraseLookup(text: String, source: Language, target: Language): String? {
        val normalized = normalizeForPhrase(text)
        val pair = SeedData.phrases.firstOrNull { phrase ->
            val sourceSide = if (source == Language.ZH) phrase.zh else phrase.en
            normalizeForPhrase(sourceSide) == normalized
        } ?: return null
        return if (target == Language.ZH) pair.zh else pair.en
    }

    private fun normalizeForPhrase(value: String): String =
        value.trim().lowercase(Locale.ROOT).trimEnd('.', '!', '?', '。', '！', '？').replace(Regex("\\s+"), " ")

    private fun demoToChinese(text: String, entries: List<DictionaryEntry>): Pair<String, Int>? {
        val regex = Regex("[A-Za-z][A-Za-z'-]*")
        val matches = regex.findAll(text).toList()
        if (matches.isEmpty()) return null
        val output = StringBuilder()
        var lastIndex = 0
        var replaced = 0
        for (match in matches) {
            output.append(text, lastIndex, match.range.first)
            val token = match.value
            val entry = entries.firstOrNull { it.word.equals(token, ignoreCase = true) }
            if (entry != null) {
                output.append(entry.definitionZh.substringBefore('；').substringBefore(';').trim())
                replaced++
            } else {
                output.append(token)
            }
            lastIndex = match.range.last + 1
        }
        output.append(text, lastIndex, text.length)
        return if (replaced > 0) output.toString().replace(Regex("\\s+"), " ").trim() to replaced else null
    }

    private fun demoToEnglish(text: String, entries: List<DictionaryEntry>): Pair<String, Int>? {
        val senseMap = LinkedHashMap<String, String>()
        for (entry in entries) {
            for (sense in senses(entry)) {
                if (sense.isNotEmpty()) senseMap.putIfAbsent(sense, entry.word)
            }
        }
        val maxLength = senseMap.keys.maxOfOrNull { it.length } ?: return null
        val output = StringBuilder()
        var index = 0
        var matched = 0
        while (index < text.length) {
            var found: String? = null
            val maxTry = minOf(maxLength, text.length - index)
            for (length in maxTry downTo 1) {
                val candidate = text.substring(index, index + length)
                if (senseMap.containsKey(candidate)) {
                    found = candidate
                    break
                }
            }
            if (found != null) {
                output.append(' ').append(senseMap[found]).append(' ')
                matched++
                index += found.length
            } else {
                output.append(text[index])
                index++
            }
        }
        if (matched == 0) return null
        return output.toString().replace(Regex("\\s+"), " ").trim() to matched
    }

    private fun senses(entry: DictionaryEntry): List<String> =
        entry.definitionZh.split('；', ';')
            .map { it.replace(Regex("[（(][^）)]*[）)]"), "").trim() }
            .filter { it.isNotEmpty() }
}
