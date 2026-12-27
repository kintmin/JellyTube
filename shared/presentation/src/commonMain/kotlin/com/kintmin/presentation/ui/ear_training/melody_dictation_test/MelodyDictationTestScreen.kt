package com.kintmin.presentation.ui.ear_training.melody_dictation_test

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.presentation.ui.ear_training.MELODY_DICTATION_TEST_NAME
import com.kintmin.presentation.ui.ear_training.MELODY_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.common.CHOICES_MAX_HEIGHT_RATIO
import com.kintmin.presentation.ui.ear_training.common.CountdownView
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.TonalityAndLevelChipsView
import com.kintmin.presentation.ui.ear_training.common.label
import com.kintmin.presentation.ui.ear_training.label
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.view.MelodyGridView
import org.koin.compose.viewmodel.koinViewModel

/** 여덟 줄이 들어가야 해서 다른 보기보다 높이를 더 쓴다. 시작하기 전에는 찍지 않으므로 안내 글에 양보한다. */
internal const val GRID_MAX_HEIGHT_RATIO = 0.75f

@Composable
fun MelodyDictationTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<MelodyDictationTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(MelodyDictationTestIntent.OnStop) }
    MelodyDictationTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun MelodyDictationTestScreen(
    navigateToBack: () -> Unit,
    data: MelodyDictationTestUiState,
    sendIntent: (MelodyDictationTestIntent) -> Unit,
) {
    Box {
        EarTestScaffold(
            title = MELODY_DICTATION_TEST_NAME,
            overline = if (data.phase == Phase.READY) MELODY_LISTENING_NAME else "${data.question.tonality.label} ${data.level.label}",
            data = data,
            statusTitle = data.statusTitle,
            statusDescription = data.statusDescription,
            onClickBack = navigateToBack,
            onClickProceed = { sendIntent(MelodyDictationTestIntent.OnClickProceed) },
            onClickPart = { sendIntent(MelodyDictationTestIntent.OnClickListen(it)) },
            choices = { modifier -> MelodyGridView(modifier = modifier, data = data, sendIntent = sendIntent) },
            aboveChoices = if (data.phase == Phase.READY) {
                {
                    TonalityAndLevelChipsView(
                        tonality = data.question.tonality,
                        level = data.level,
                        onSelectTonality = { sendIntent(MelodyDictationTestIntent.OnSelectTonality(it)) },
                        onSelectLevel = { sendIntent(MelodyDictationTestIntent.OnSelectLevel(it)) },
                    )
                }
            } else {
                null
            },
            choicesMaxHeightRatio = if (data.phase == Phase.READY) CHOICES_MAX_HEIGHT_RATIO else GRID_MAX_HEIGHT_RATIO,
        )
        CountdownView(modifier = Modifier.align(Alignment.Center), countdown = data.sounding?.countdown)
    }
}

@Preview
@Composable
private fun MelodyDictationTestScreenPreview() {
    JellyTubeTheme {
        MelodyDictationTestScreen(
            navigateToBack = {},
            data = MelodyDictationTestUiState.of(EarTestLevel.ADVANCED).copy(phase = Phase.GRADED, chosen = mapOf(0 to 0, 3 to 4)),
            sendIntent = {},
        )
    }
}
