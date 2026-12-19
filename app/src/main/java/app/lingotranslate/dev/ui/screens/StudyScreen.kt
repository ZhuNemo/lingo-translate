package app.lingotranslate.dev.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.lingotranslate.dev.R
import app.lingotranslate.dev.ui.theme.LingoMotion

enum class StudyTab(val labelRes: Int) {
    VOCABULARY(R.string.study_tab_vocab),
    REVIEW(R.string.study_tab_review)
}

/** Learn tab: merges Vocabulary and Review under one top-level destination. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyScreen(onOpenDictionary: () -> Unit) {
    var tabName by rememberSaveable { mutableStateOf(StudyTab.VOCABULARY.name) }
    val tab = StudyTab.entries.firstOrNull { it.name == tabName } ?: StudyTab.VOCABULARY

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.study_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    StudyTab.entries.forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = tab == item,
                            onClick = { tabName = item.name },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = StudyTab.entries.size),
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (item == StudyTab.VOCABULARY) Icons.Filled.Style else Icons.Filled.Quiz,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(item.labelRes), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            AnimatedContent(
                targetState = tab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.97f, animationSpec = LingoMotion.spatial())) togetherWith
                        (fadeOut(tween(110)) + scaleOut(targetScale = 0.985f))
                },
                label = "studyTabTransition"
            ) { current ->
                when (current) {
                    StudyTab.VOCABULARY -> VocabularyPane(onOpenDictionary = onOpenDictionary)
                    StudyTab.REVIEW -> ReviewPane(
                        onGoVocabulary = { tabName = StudyTab.VOCABULARY.name }
                    )
                }
            }
        }
    }
}
