package app.lingotranslate.dev.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lingotranslate.core.model.AppSettings
import app.lingotranslate.core.model.ExamTag
import app.lingotranslate.dev.R
import app.lingotranslate.dev.ui.theme.LingoMotion
import app.lingotranslate.dev.ui.theme.LingoTheme
import app.lingotranslate.dev.ui.viewmodel.AppViewModel
import org.koin.androidx.compose.koinViewModel

enum class MainTab(
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    HOME(R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    STUDY(R.string.nav_study, Icons.Outlined.School, Icons.Filled.School)
}

private sealed interface Overlay {
    data class Dictionary(val tag: ExamTag?) : Overlay
    data object History : Overlay
    data object Settings : Overlay

    companion object {
        fun fromKey(key: String?): Overlay? = when {
            key == null -> null
            key == "settings" -> Settings
            key == "history" -> History
            key.startsWith("dict:") -> Dictionary(
                key.removePrefix("dict:").takeIf { it.isNotEmpty() }?.let(ExamTag::fromKey)
            )
            else -> null
        }
    }
}

@Composable
fun LingoApp() {
    val appViewModel: AppViewModel = koinViewModel()
    val settings by appViewModel.settings.collectAsStateWithLifecycle()
    LingoTheme(settings = settings) {
        AppRoot(settings = settings)
    }
}

@Composable
private fun AppRoot(settings: AppSettings) {
    var selectedTabName by rememberSaveable { mutableStateOf(MainTab.HOME.name) }
    var overlayKey by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedTab = MainTab.entries.firstOrNull { it.name == selectedTabName } ?: MainTab.HOME
    val overlay = Overlay.fromKey(overlayKey)

    BackHandler(enabled = overlay != null) { overlayKey = null }
    BackHandler(enabled = overlay == null && selectedTab == MainTab.STUDY) {
        selectedTabName = MainTab.HOME.name
    }

    AnimatedContent(
        targetState = overlayKey,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = LingoMotion.spatial())) togetherWith
                (fadeOut(tween(140)) + scaleOut(targetScale = 0.985f))
        },
        label = "overlayTransition"
    ) { key ->
        when (val current = Overlay.fromKey(key)) {
            is Overlay.Dictionary -> DictionaryScreen(
                initialTag = current.tag,
                onBack = { overlayKey = null }
            )
            Overlay.History -> HistoryScreen(onBack = { overlayKey = null })
            Overlay.Settings -> SettingsScreen(onClose = { overlayKey = null })
            null -> MainScaffold(
                selectedTab = selectedTab,
                onSelectTab = { selectedTabName = it.name },
                onOpenDictionary = { tag -> overlayKey = if (tag == null) "dict:" else "dict:${tag.key}" },
                onOpenHistory = { overlayKey = "history" },
                onOpenSettings = { overlayKey = "settings" }
            )
        }
    }
}

@Composable
private fun MainScaffold(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onOpenDictionary: (ExamTag?) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val expanded = maxWidth >= 720.dp
        val content: @Composable () -> Unit = {
            when (selectedTab) {
                MainTab.HOME -> HomeScreen(
                    onOpenSettings = onOpenSettings,
                    onOpenHistory = onOpenHistory,
                    onOpenDictionary = onOpenDictionary
                )
                MainTab.STUDY -> StudyScreen(
                    onOpenDictionary = { onOpenDictionary(null) }
                )
            }
        }
        if (expanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    Spacer(Modifier.weight(1f))
                    MainTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.icon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    content()
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    ExpressiveBottomBar(selected = selectedTab, onSelect = onSelectTab)
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    content()
                }
            }
        }
    }
}

/** Floating capsule navigation bar with a spring-expanding active pill (M3 Expressive style). */
@Composable
private fun ExpressiveBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            tonalElevation = 2.dp,
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val isSelected = tab == selected
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.92f else 1f,
                        animationSpec = LingoMotion.spatialFast(),
                        label = "navItemPress"
                    )
                    Surface(
                        onClick = { onSelect(tab) },
                        shape = CircleShape,
                        color = if (isSelected) colors.primaryContainer else Color.Transparent,
                        contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        interactionSource = interaction,
                        modifier = Modifier.graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                                contentDescription = stringResource(tab.labelRes),
                                modifier = Modifier.size(24.dp)
                            )
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn(tween(180)) + expandHorizontally(
                                    animationSpec = LingoMotion.spatial(),
                                    expandFrom = Alignment.Start
                                ),
                                exit = fadeOut(tween(90)) + shrinkHorizontally(
                                    animationSpec = LingoMotion.spatialFast(),
                                    shrinkTowards = Alignment.Start
                                )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
