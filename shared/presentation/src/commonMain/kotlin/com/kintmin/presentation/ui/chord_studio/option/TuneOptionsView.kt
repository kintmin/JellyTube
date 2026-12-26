package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.domain.chord_studio.rule.MIN_BARS_IN_CONTOUR
import com.kintmin.domain.chord_studio.rule.MIN_BARS_IN_FORM
import com.kintmin.presentation.component.core.OptionRow
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.text

/** 멜로디를 통째로 바꾸는 것들. 마디가 모자라 골라도 소리가 그대로인 줄은 두지 않는다. */
@Composable
internal fun TuneOptionsView(
    tune: Tune,
    barCount: Int,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        DescribedOptionRow(
            title = "리듬",
            options = TuneRhythm.entries,
            selected = tune.rhythm,
            labelOf = { it.text.name },
            description = tune.rhythm.text.description,
            onSelect = { sendIntent(ChordStudioIntent.OnSelectRhythm(it)) },
        )
        if (barCount >= MIN_BARS_IN_CONTOUR) {
            DescribedOptionRow(
                title = "굴곡",
                options = TuneContour.entries,
                selected = tune.contour,
                labelOf = { it.text.name },
                description = tune.contour.text.description,
                onSelect = { sendIntent(ChordStudioIntent.OnSelectContour(it)) },
            )
        }
        if (barCount >= MIN_BARS_IN_FORM) {
            DescribedOptionRow(
                title = "짜임",
                options = TuneForm.entries,
                selected = tune.form,
                labelOf = { it.text.name },
                description = tune.form.text.description,
                onSelect = { sendIntent(ChordStudioIntent.OnSelectForm(it)) },
            )
        }
        DescribedOptionRow(
            title = "꾸밈",
            options = TuneOrnament.entries,
            selected = tune.ornament,
            labelOf = { it.label },
            description = tune.ornament.description,
            onSelect = { sendIntent(ChordStudioIntent.OnSelectOrnament(it)) },
        )
        // 한 마디뿐이면 맺는 마디라 뒤집을 것이 없다.
        if (barCount > 1) {
            OptionRow(title = "방향") {
                AssistChip(
                    onClick = { sendIntent(ChordStudioIntent.OnClickFlip) },
                    label = { Text("위아래 뒤집기") },
                )
            }
            OptionDescription("반행. 되풀이하는 마디에서 올라가던 음은 내려가고, 내려가던 음은 올라갑니다.")
        }
        FlowRow(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING_TUNE)) },
                colors = JellyTubeButtonColors.secondary(),
            ) {
                Text(text = "다른 멜로디 듣기", maxLines = 1)
            }
            OutlinedButton(onClick = { sendIntent(ChordStudioIntent.OnRemoveTune) }, colors = JellyTubeButtonColors.removal()) {
                Text(text = "멜로디 빼기", maxLines = 1)
            }
        }
    }
}

@Preview
@Composable
private fun TuneOptionsViewPreview() {
    val tune = Tune(
        skeleton = listOf(76, 77, 74, 72),
        tonicPitchClass = 0,
        rhythm = TuneRhythm.TALK,
        contour = TuneContour.FALL,
        form = TuneForm.PERIOD,
    )
    JellyTubeTheme { TuneOptionsView(tune = tune, barCount = tune.skeleton.size, sendIntent = {}) }
}
