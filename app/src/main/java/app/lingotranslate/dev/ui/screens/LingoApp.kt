package app.lingotranslate.dev.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lingotranslate.core.model.AppSettings
import app.lingotranslate.core.model.ExamTag
import app.lingotranslate.dev.R
import app.lingotranslate.dev.ui.theme.LingoTheme
import app.lingotranslate.dev.ui.viewmodel.AppViewModel
import org.koin.androidx.compose.koinViewModel

enum class MainTab(
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    HOME(R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    TRANSLATE(R.string.nav_translate, Icons.Outlined.Translate, Icons.Filled.Translate),
    VOCABULARY(R.string.nav_vocabulary, Icons.Outlined.Style, Icons.Filled.Style),
    REVIEW(R.string.nav_review, Icons.Outlined.Quiz, Icons.Filled.Quiz),
    SETTINGS(R.string.nav_settings, Icons.Outlined.Settings, Icons.Filled.Settings)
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
    var dictionaryOpen by rememberSaveable { mutableStateOf(false) }
    var dictionaryTagKey by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedTab = MainTab.entries.firstOrNull { it.name == selectedTabName } ?: MainTab.HOME

    BackHandler(enabled = dictionaryOpen) { dictionaryOpen = false }
    BackHandler(enabled = !dictionaryOpen && selectedTab != MainTab.HOME) {
        selectedTabName = MainTab.HOME.name
    }

    if (dictionaryOpen) {
        DictionaryScreen(
            initialTag = dictionaryTagKey?.let { ExamTag.fromKey(it) },
            onBack = { dictionaryOpen = false }
        )
        return
    }

    val openDictionary: (ExamTag?) -> Unit = { tag ->
        dictionaryTagKey = tag?.key
        dictionaryOpen = true
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val expanded = maxWidth >= 720.dp
        if (expanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    Spacer(Modifier.weight(1f))
                    MainTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { selectedTabName = tab.name },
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
                    TabContent(
                        tab = selectedTab,
                        onSelectTab = { selectedTabName = it.name },
                        onOpenDictionary = openDictionary
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        MainTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTabName = tab.name },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    TabContent(
                        tab = selectedTab,
                        onSelectTab = { selectedTabName = it.name },
                        onOpenDictionary = openDictionary
                    )
                }
            }
        }
    }
}

@Composable
private fun TabContent(
    tab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onOpenDictionary: (ExamTag?) -> Unit
) {
    when (tab) {
        MainTab.HOME -> HomeScreen(
            onStartTranslate = { onSelectTab(MainTab.TRANSLATE) },
            onOpenDictionary = { tag -> onOpenDictionary(tag) }
        )
        MainTab.TRANSLATE -> TranslateScreen()
        MainTab.VOCABULARY -> VocabularyScreen(
            onOpenDictionary = { onOpenDictionary(null) }
        )
        MainTab.REVIEW -> ReviewScreen(
            onGoVocabulary = { onSelectTab(MainTab.VOCABULARY) }
        )
        MainTab.SETTINGS -> SettingsScreen()
    }
}
