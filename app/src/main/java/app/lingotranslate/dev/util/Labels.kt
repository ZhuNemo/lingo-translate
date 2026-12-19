package app.lingotranslate.dev.util

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import app.lingotranslate.core.model.ExamTag
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderType
import app.lingotranslate.dev.R

@Composable
fun languageLabel(language: Language): String = stringResource(
    when (language) {
        Language.AUTO -> R.string.lang_auto
        Language.ZH -> R.string.lang_zh
        Language.EN -> R.string.lang_en
        Language.JA -> R.string.lang_ja
        Language.KO -> R.string.lang_ko
        Language.FR -> R.string.lang_fr
        Language.DE -> R.string.lang_de
        Language.ES -> R.string.lang_es
        Language.RU -> R.string.lang_ru
    }
)

@Composable
fun examTagLabel(tag: ExamTag): String = stringResource(
    when (tag) {
        ExamTag.ZHONGKAO -> R.string.exam_zhongkao
        ExamTag.GAOKAO -> R.string.exam_gaokao
        ExamTag.CET4 -> R.string.exam_cet4
        ExamTag.CET6 -> R.string.exam_cet6
        ExamTag.KAOYAN -> R.string.exam_kaoyan
        ExamTag.IELTS -> R.string.exam_ielts
        ExamTag.TOEFL -> R.string.exam_toefl
    }
)

@Composable
fun examTagLabelByKey(key: String): String = ExamTag.fromKey(key)?.let { examTagLabel(it) } ?: key

@Composable
fun masteryLabel(level: Int): String = stringResource(
    when (level.coerceIn(0, 3)) {
        0 -> R.string.vocab_mastery_0
        1 -> R.string.vocab_mastery_1
        2 -> R.string.vocab_mastery_2
        else -> R.string.vocab_mastery_3
    }
)

@Composable
fun providerTypeLabel(type: ProviderType): String = stringResource(
    when (type) {
        ProviderType.AUTO -> R.string.settings_provider_auto
        ProviderType.BAIDU -> R.string.settings_provider_baidu
        ProviderType.OFFLINE -> R.string.settings_provider_offline
    }
)

@Composable
fun paletteLabel(id: String): String = stringResource(
    when (id) {
        "purple" -> R.string.settings_seed_purple
        "blue" -> R.string.settings_seed_blue
        "orange" -> R.string.settings_seed_orange
        "green" -> R.string.settings_seed_green
        "rose" -> R.string.settings_seed_rose
        else -> R.string.settings_seed_teal
    }
)

@Composable
fun examTagColors(tag: ExamTag): Pair<Color, Color> = when (tag) {
    ExamTag.ZHONGKAO, ExamTag.CET6, ExamTag.TOEFL -> MaterialTheme.colorScheme.primaryContainer to
        MaterialTheme.colorScheme.onPrimaryContainer
    ExamTag.GAOKAO, ExamTag.KAOYAN -> MaterialTheme.colorScheme.secondaryContainer to
        MaterialTheme.colorScheme.onSecondaryContainer
    ExamTag.CET4, ExamTag.IELTS -> MaterialTheme.colorScheme.tertiaryContainer to
        MaterialTheme.colorScheme.onTertiaryContainer
}

fun maskAppId(appId: String): String {
    val trimmed = appId.trim()
    return when {
        trimmed.isEmpty() -> ""
        trimmed.length <= 4 -> "••••"
        trimmed.length <= 8 -> trimmed.take(2) + "••••" + trimmed.takeLast(2)
        else -> trimmed.take(4) + "••••" + trimmed.takeLast(2)
    }
}
