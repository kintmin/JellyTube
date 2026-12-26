package com.kintmin.presentation.ui.ear_training

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.rule.BASS_LINE_LENGTH
import com.kintmin.domain.ear_training.rule.PROGRESSION_LENGTH
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.presentation.component.core.list.ActionRowNavigateIcon
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar

@Composable
fun EarTrainingScreen(
    navigateToBack: () -> Unit,
    navigateToPitchTest: (PitchTest) -> Unit,
    navigateToIntervalTest: () -> Unit,
    navigateToChordKindTest: () -> Unit,
    navigateToCadenceTest: () -> Unit,
    navigateToBassLineTest: () -> Unit,
    navigateToProgressionTest: () -> Unit,
    navigateToMelodyChordTest: () -> Unit,
    navigateToMelodyVariationTest: () -> Unit,
    navigateToMelodyDictationTest: () -> Unit,
    navigateToMeterTest: () -> Unit,
    navigateToPolyrhythmTest: () -> Unit,
    navigateToRhythmTest: (RhythmTest) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "음감 테스트", onClickBack = navigateToBack) },
    ) { innerPadding ->
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(innerPadding)) {
            PitchTest.entries.groupBy { it.isRelative }.entries.forEachIndexed { index, (isRelative, tests) ->
                SectionHeader(text = tests.first().senseName, showDivider = index > 0)
                if (isRelative) {
                    TestRow(
                        title = INTERVAL_TEST_NAME,
                        summary = "두 음을 듣고 장3도, 완전5도 같은 둘 사이의 거리를 맞힙니다",
                        onClick = navigateToIntervalTest,
                    )
                }
                tests.forEach { test ->
                    TestRow(title = test.amountName, summary = test.summary, onClick = { navigateToPitchTest(test) })
                }
            }
            SectionHeader(text = CHORD_LISTENING_NAME, showDivider = true)
            TestRow(
                title = CHORD_KIND_TEST_NAME,
                summary = "화음 하나를 듣고 장3화음, 단3화음 같은 종류를 맞힙니다",
                onClick = navigateToChordKindTest,
            )
            TestRow(
                title = CADENCE_TEST_NAME,
                summary = "이어지는 화음이 완전히 끝났는지, 더 이어질 것 같은지 맞힙니다",
                onClick = navigateToCadenceTest,
            )
            TestRow(
                title = BASS_LINE_TEST_NAME,
                summary = "이어지는 화음 ${BASS_LINE_LENGTH}개에서 가장 낮은 음의 움직임을 맞힙니다",
                onClick = navigateToBassLineTest,
            )
            TestRow(
                title = PROGRESSION_TEST_NAME,
                summary = "이어지는 화음 ${PROGRESSION_LENGTH}개가 그 조의 몇 번째 화음인지 맞힙니다",
                onClick = navigateToProgressionTest,
            )
            TestRow(
                title = MELODY_CHORD_TEST_NAME,
                summary = "멜로디의 음이 화음에 들어 있는지, 화음의 어떤 음인지 맞힙니다",
                onClick = navigateToMelodyChordTest,
            )
            SectionHeader(text = MELODY_LISTENING_NAME, showDivider = true)
            TestRow(
                title = MELODY_VARIATION_TEST_NAME,
                summary = "멜로디가 되풀이되면서 어떻게 바뀌었는지 맞힙니다",
                onClick = navigateToMelodyVariationTest,
            )
            TestRow(
                title = MELODY_DICTATION_TEST_NAME,
                summary = "기준이 되는 음을 듣고, 이어지는 멜로디의 음을 격자에 옮겨 찍습니다",
                onClick = navigateToMelodyDictationTest,
            )
            SectionHeader(text = RHYTHM_LISTENING_NAME, showDivider = true)
            TestRow(
                title = METER_TEST_NAME,
                summary = "몇 마디를 듣고 4박자, 3박자부터 5박자, 7박자까지 가려 맞힙니다",
                onClick = navigateToMeterTest,
            )
            TestRow(
                title = POLYRHYTHM_TEST_NAME,
                summary = "겹쳐 울리는 두 리듬이 셋 대 둘인지, 넷 대 셋인지 맞힙니다",
                onClick = navigateToPolyrhythmTest,
            )
            RhythmTest.entries.forEach { test ->
                TestRow(title = test.label, summary = test.summary, onClick = { navigateToRhythmTest(test) })
            }
        }
    }
}

@Composable
private fun TestRow(title: String, summary: String, onClick: () -> Unit) {
    ActionRow(
        title = title,
        description = summary,
        onClick = onClick,
        trailing = { ActionRowNavigateIcon(contentDescription = null) },
    )
}

@Preview
@Composable
private fun EarTrainingScreenPreview() {
    JellyTubeTheme {
        EarTrainingScreen(
            navigateToBack = {},
            navigateToPitchTest = {},
            navigateToIntervalTest = {},
            navigateToChordKindTest = {},
            navigateToCadenceTest = {},
            navigateToBassLineTest = {},
            navigateToProgressionTest = {},
            navigateToMelodyChordTest = {},
            navigateToMelodyVariationTest = {},
            navigateToMelodyDictationTest = {},
            navigateToMeterTest = {},
            navigateToPolyrhythmTest = {},
            navigateToRhythmTest = {},
        )
    }
}
