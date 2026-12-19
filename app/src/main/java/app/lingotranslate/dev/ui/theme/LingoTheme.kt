package app.lingotranslate.dev.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import app.lingotranslate.core.model.AppSettings
import app.lingotranslate.core.model.ThemeMode
import app.lingotranslate.dev.R

val LocalClassroomMode = staticCompositionLocalOf { false }

data class SeedPalette(
    val id: String,
    val argb: Long,
    val light: ColorScheme,
    val dark: ColorScheme
)

val LingoShapes = androidx.compose.material3.Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** Six hand-tuned seed palettes. The first one matches AppSettings.DEFAULT_SEED. */
val SeedPalettes: List<SeedPalette> = listOf(
    SeedPalette(
        id = "teal",
        argb = 0xFF006A6AL,
        light = lightScheme(
            primary = Color(0xFF006A6A), onPrimary = Color.White, primaryContainer = Color(0xFF9CF1EF), onPrimaryContainer = Color(0xFF002020),
            secondary = Color(0xFF4A6363), onSecondary = Color.White, secondaryContainer = Color(0xFFCCE8E7), onSecondaryContainer = Color(0xFF051F1F),
            tertiary = Color(0xFF4B607C), onTertiary = Color.White, tertiaryContainer = Color(0xFFD3E4FF), onTertiaryContainer = Color(0xFF041C35)
        ),
        dark = darkScheme(
            primary = Color(0xFF80D5D4), onPrimary = Color(0xFF003737), primaryContainer = Color(0xFF004F4F), onPrimaryContainer = Color(0xFF9CF1EF),
            secondary = Color(0xFFB1CCCB), onSecondary = Color(0xFF1C3535), secondaryContainer = Color(0xFF334A4A), onSecondaryContainer = Color(0xFFCCE8E7),
            tertiary = Color(0xFFB3C8E8), onTertiary = Color(0xFF1C314B), tertiaryContainer = Color(0xFF334863), onTertiaryContainer = Color(0xFFD3E4FF)
        )
    ),
    SeedPalette(
        id = "purple",
        argb = 0xFF6750A4L,
        light = lightScheme(
            primary = Color(0xFF6750A4), onPrimary = Color.White, primaryContainer = Color(0xFFEADDFF), onPrimaryContainer = Color(0xFF21005D),
            secondary = Color(0xFF625B71), onSecondary = Color.White, secondaryContainer = Color(0xFFE8DEF8), onSecondaryContainer = Color(0xFF1D192B),
            tertiary = Color(0xFF7D5260), onTertiary = Color.White, tertiaryContainer = Color(0xFFFFD8E4), onTertiaryContainer = Color(0xFF31111D)
        ),
        dark = darkScheme(
            primary = Color(0xFFD0BCFF), onPrimary = Color(0xFF381E72), primaryContainer = Color(0xFF4F378B), onPrimaryContainer = Color(0xFFEADDFF),
            secondary = Color(0xFFCCC2DC), onSecondary = Color(0xFF332D41), secondaryContainer = Color(0xFF4A4458), onSecondaryContainer = Color(0xFFE8DEF8),
            tertiary = Color(0xFFEFB8C8), onTertiary = Color(0xFF492532), tertiaryContainer = Color(0xFF633B48), onTertiaryContainer = Color(0xFFFFD8E4)
        )
    ),
    SeedPalette(
        id = "blue",
        argb = 0xFF0061A4L,
        light = lightScheme(
            primary = Color(0xFF0061A4), onPrimary = Color.White, primaryContainer = Color(0xFFD1E4FF), onPrimaryContainer = Color(0xFF001D36),
            secondary = Color(0xFF535F70), onSecondary = Color.White, secondaryContainer = Color(0xFFD7E3F7), onSecondaryContainer = Color(0xFF101C2B),
            tertiary = Color(0xFF6B5778), onTertiary = Color.White, tertiaryContainer = Color(0xFFF2DAFF), onTertiaryContainer = Color(0xFF251431)
        ),
        dark = darkScheme(
            primary = Color(0xFF9ECAFF), onPrimary = Color(0xFF003258), primaryContainer = Color(0xFF00497D), onPrimaryContainer = Color(0xFFD1E4FF),
            secondary = Color(0xFFBBC7DB), onSecondary = Color(0xFF253140), secondaryContainer = Color(0xFF3B4857), onSecondaryContainer = Color(0xFFD7E3F7),
            tertiary = Color(0xFFD6BEEE), onTertiary = Color(0xFF3B2948), tertiaryContainer = Color(0xFF523F5F), onTertiaryContainer = Color(0xFFF2DAFF)
        )
    ),
    SeedPalette(
        id = "orange",
        argb = 0xFF9A4600L,
        light = lightScheme(
            primary = Color(0xFF9A4600), onPrimary = Color.White, primaryContainer = Color(0xFFFFDCC2), onPrimaryContainer = Color(0xFF311300),
            secondary = Color(0xFF76584A), onSecondary = Color.White, secondaryContainer = Color(0xFFFFDBCB), onSecondaryContainer = Color(0xFF2C160B),
            tertiary = Color(0xFF5F6135), onTertiary = Color.White, tertiaryContainer = Color(0xFFE4E6AE), onTertiaryContainer = Color(0xFF1C1D00)
        ),
        dark = darkScheme(
            primary = Color(0xFFFFB784), onPrimary = Color(0xFF522300), primaryContainer = Color(0xFF733700), onPrimaryContainer = Color(0xFFFFDCC2),
            secondary = Color(0xFFE5BEB0), onSecondary = Color(0xFF432B20), secondaryContainer = Color(0xFF5C4135), onSecondaryContainer = Color(0xFFFFDBCB),
            tertiary = Color(0xFFC8CA95), onTertiary = Color(0xFF313308), tertiaryContainer = Color(0xFF47491F), onTertiaryContainer = Color(0xFFE4E6AE)
        )
    ),
    SeedPalette(
        id = "green",
        argb = 0xFF2E6B4FL,
        light = lightScheme(
            primary = Color(0xFF2E6B4F), onPrimary = Color.White, primaryContainer = Color(0xFFB4F1CF), onPrimaryContainer = Color(0xFF002114),
            secondary = Color(0xFF506353), onSecondary = Color.White, secondaryContainer = Color(0xFFD3E8D4), onSecondaryContainer = Color(0xFF0E1F13),
            tertiary = Color(0xFF3B6470), onTertiary = Color.White, tertiaryContainer = Color(0xFFBFE9F7), onTertiaryContainer = Color(0xFF001F27)
        ),
        dark = darkScheme(
            primary = Color(0xFF99D5B3), onPrimary = Color(0xFF003824), primaryContainer = Color(0xFF154F37), onPrimaryContainer = Color(0xFFB4F1CF),
            secondary = Color(0xFFB7CCB9), onSecondary = Color(0xFF233427), secondaryContainer = Color(0xFF394B3C), onSecondaryContainer = Color(0xFFD3E8D4),
            tertiary = Color(0xFFA4CDDB), onTertiary = Color(0xFF053641), tertiaryContainer = Color(0xFF214C58), onTertiaryContainer = Color(0xFFBFE9F7)
        )
    ),
    SeedPalette(
        id = "rose",
        argb = 0xFF9C405EL,
        light = lightScheme(
            primary = Color(0xFF9C405E), onPrimary = Color.White, primaryContainer = Color(0xFFFFD9E2), onPrimaryContainer = Color(0xFF3F001D),
            secondary = Color(0xFF74565F), onSecondary = Color.White, secondaryContainer = Color(0xFFFFD9E2), onSecondaryContainer = Color(0xFF2B151C),
            tertiary = Color(0xFF7C5635), onTertiary = Color.White, tertiaryContainer = Color(0xFFFFDCC2), onTertiaryContainer = Color(0xFF2E1500)
        ),
        dark = darkScheme(
            primary = Color(0xFFFFB1C8), onPrimary = Color(0xFF5E1133), primaryContainer = Color(0xFF7D2948), onPrimaryContainer = Color(0xFFFFD9E2),
            secondary = Color(0xFFE3BDC6), onSecondary = Color(0xFF422931), secondaryContainer = Color(0xFF5B3F47), onSecondaryContainer = Color(0xFFFFD9E2),
            tertiary = Color(0xFFEFBC94), onTertiary = Color(0xFF472A0D), tertiaryContainer = Color(0xFF603F20), onTertiaryContainer = Color(0xFFFFDCC2)
        )
    )
)

private fun lightScheme(
    primary: Color, onPrimary: Color, primaryContainer: Color, onPrimaryContainer: Color,
    secondary: Color, onSecondary: Color, secondaryContainer: Color, onSecondaryContainer: Color,
    tertiary: Color, onTertiary: Color, tertiaryContainer: Color, onTertiaryContainer: Color
): ColorScheme = lightColorScheme(
    primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
    secondary = secondary, onSecondary = onSecondary, secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary, onTertiary = onTertiary, tertiaryContainer = tertiaryContainer, onTertiaryContainer = onTertiaryContainer,
    background = Color(0xFFFCF9F6), onBackground = Color(0xFF1B1B1A),
    surface = Color(0xFFFCF9F6), onSurface = Color(0xFF1B1B1A),
    surfaceVariant = Color(0xFFECE7E2), onSurfaceVariant = Color(0xFF4B4642),
    surfaceTint = primary, inverseSurface = Color(0xFF30302E), inverseOnSurface = Color(0xFFF3F0EC), inversePrimary = primary,
    error = Color(0xFFBA1A1A), onError = Color.White, errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF7D7772), outlineVariant = Color(0xFFCFC8C2), scrim = Color.Black,
    surfaceBright = Color(0xFFFCF9F6), surfaceDim = Color(0xFFDCD9D5),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF7F3EF),
    surfaceContainer = Color(0xFFF1EDE8), surfaceContainerHigh = Color(0xFFEBE7E2), surfaceContainerHighest = Color(0xFFE5E0DB)
)

private fun darkScheme(
    primary: Color, onPrimary: Color, primaryContainer: Color, onPrimaryContainer: Color,
    secondary: Color, onSecondary: Color, secondaryContainer: Color, onSecondaryContainer: Color,
    tertiary: Color, onTertiary: Color, tertiaryContainer: Color, onTertiaryContainer: Color
): ColorScheme = darkColorScheme(
    primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
    secondary = secondary, onSecondary = onSecondary, secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary, onTertiary = onTertiary, tertiaryContainer = tertiaryContainer, onTertiaryContainer = onTertiaryContainer,
    background = Color(0xFF131313), onBackground = Color(0xFFE7E2DD),
    surface = Color(0xFF131313), onSurface = Color(0xFFE7E2DD),
    surfaceVariant = Color(0xFF4A4642), onSurfaceVariant = Color(0xFFD0C8C2),
    surfaceTint = primary, inverseSurface = Color(0xFFE7E2DD), inverseOnSurface = Color(0xFF30302E), inversePrimary = primary,
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005), errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF99908A), outlineVariant = Color(0xFF4A4642), scrim = Color.Black,
    surfaceBright = Color(0xFF393937), surfaceDim = Color(0xFF131313),
    surfaceContainerLowest = Color(0xFF0E0E0D), surfaceContainerLow = Color(0xFF1B1A19),
    surfaceContainer = Color(0xFF1F1E1D), surfaceContainerHigh = Color(0xFF2A2827), surfaceContainerHighest = Color(0xFF353230)
)

private fun ColorScheme.withAmoled(enabled: Boolean, dark: Boolean): ColorScheme {
    if (!enabled || !dark) return this
    return copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF050505),
        surfaceContainer = Color(0xFF0A0A0A),
        surfaceContainerHigh = Color(0xFF101010),
        surfaceContainerHighest = Color(0xFF161616),
        surfaceDim = Color.Black,
        surfaceBright = Color(0xFF1C1C1C),
        // Keep a hairline separation between cards without lifting the background off pure black.
        outlineVariant = Color(0xFF2A2A2A)
    )
}

private fun buildTypography(scale: Float): Typography {
    val base = Typography()
    fun TextUnit.scaled(): TextUnit = if (value.isNaN()) this else this * scale
    fun TextStyle.scaled(): TextStyle = copy(
        fontFamily = FontFamily.Default,
        fontSize = fontSize.scaled(),
        lineHeight = lineHeight.scaled(),
        letterSpacing = letterSpacing.scaled()
    )
    return Typography(
        displayLarge = base.displayLarge.scaled(),
        displayMedium = base.displayMedium.scaled(),
        displaySmall = base.displaySmall.scaled(),
        headlineLarge = base.headlineLarge.scaled(),
        headlineMedium = base.headlineMedium.scaled(),
        headlineSmall = base.headlineSmall.scaled(),
        titleLarge = base.titleLarge.scaled(),
        titleMedium = base.titleMedium.scaled(),
        titleSmall = base.titleSmall.scaled(),
        bodyLarge = base.bodyLarge.scaled(),
        bodyMedium = base.bodyMedium.scaled(),
        bodySmall = base.bodySmall.scaled(),
        labelLarge = base.labelLarge.scaled(),
        labelMedium = base.labelMedium.scaled(),
        labelSmall = base.labelSmall.scaled()
    )
}

@Composable
fun LingoTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val view = LocalView.current
    val colorScheme = remember(context, dark, settings.dynamicColor, settings.seedColorArgb, settings.amoledBlack) {
        val base = if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            val palette = SeedPalettes.firstOrNull { it.argb == settings.seedColorArgb } ?: SeedPalettes.first()
            if (dark) palette.dark else palette.light
        }
        base.withAmoled(settings.amoledBlack, dark)
    }
    val typography = remember(settings.classroomMode) { buildTypography(if (settings.classroomMode) 1.16f else 1f) }

    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
        // Compose paints the real surface, but the Activity window behind it (visible during
        // overscroll/transitions) must also be pure black in AMOLED mode.
        if (dark && settings.amoledBlack) {
            window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.BLACK))
        } else {
            window.setBackgroundDrawableResource(R.color.window_background)
        }
    }

    CompositionLocalProvider(LocalClassroomMode provides settings.classroomMode) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = LingoShapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
