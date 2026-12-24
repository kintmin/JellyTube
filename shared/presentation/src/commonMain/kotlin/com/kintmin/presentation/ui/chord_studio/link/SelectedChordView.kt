package com.kintmin.presentation.ui.chord_studio.link

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeIconButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.presentation.extension.beatLabelOf
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState

/** 고른 화음에 하는 일. [lengthTick] 은 이 화음이 이어 울리는 길이고, 화음마다의 길이가 없는 방식으로 치면 null 이다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SelectedChordView(
    progression: ChordProgression,
    index: Int,
    lengthTick: Int?,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(horizontal = screenHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = { sendIntent(ChordStudioIntent.OnInsertLink) },
            colors = JellyTubeButtonColors.secondary(),
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        ) {
            Icon(modifier = Modifier.size(ButtonDefaults.IconSize), imageVector = Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text("뒤에 끼우기")
        }
        OutlinedButton(onClick = { sendIntent(ChordStudioIntent.OnRemoveLink) }, colors = JellyTubeButtonColors.removal()) {
            Text("빼기")
        }
        TextButton(
            onClick = { sendIntent(ChordStudioIntent.OnClickShowChord(progression.sampleAt(index))) },
            colors = JellyTubeButtonColors.text(),
        ) {
            Text("화음 보기")
        }
        if (lengthTick != null) {
            StepRow(title = "길이") {
                StepButton(
                    icon = Icons.Rounded.Remove,
                    description = "짧게",
                    isEnabled = progression.links[index].halves > 1,
                    onClick = { sendIntent(ChordStudioIntent.OnLengthenLink(halves = -1)) },
                )
                Text(text = beatLabelOf(lengthTick), style = MaterialTheme.typography.titleMedium)
                StepButton(
                    icon = Icons.Rounded.Add,
                    description = "길게",
                    isEnabled = true,
                    onClick = { sendIntent(ChordStudioIntent.OnLengthenLink(halves = 1)) },
                )
            }
        }
        StepRow(title = "자리") {
            StepButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                description = "앞으로 옮기기",
                isEnabled = index > 0,
                onClick = { sendIntent(ChordStudioIntent.OnMoveLink(steps = -1)) },
            )
            StepButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                description = "뒤로 옮기기",
                isEnabled = index < progression.links.lastIndex,
                onClick = { sendIntent(ChordStudioIntent.OnMoveLink(steps = 1)) },
            )
        }
    }
}

@Composable
private fun StepRow(title: String, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            modifier = Modifier.padding(end = 4.dp),
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = JellyTubeTheme.colors.contentMuted,
        )
        content()
    }
}

@Composable
private fun StepButton(icon: ImageVector, description: String, isEnabled: Boolean, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, enabled = isEnabled, colors = JellyTubeIconButtonColors.tonalStep()) {
        Icon(imageVector = icon, contentDescription = description)
    }
}

@Preview
@Composable
private fun SelectedChordViewPreview() {
    JellyTubeTheme {
        SelectedChordView(
            progression = ChordStudioUiState().songOf(SongTheme.RAINY_WINDOW).progression,
            index = 2,
            lengthTick = 4 * MelodyNote.TICKS_PER_BEAT,
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun StepRowPreview() {
    JellyTubeTheme { StepRow(title = "길이") { Text("4박") } }
}

@Preview
@Composable
private fun StepButtonPreview() {
    JellyTubeTheme { StepButton(icon = Icons.Rounded.Add, description = "길게", isEnabled = true, onClick = {}) }
}
