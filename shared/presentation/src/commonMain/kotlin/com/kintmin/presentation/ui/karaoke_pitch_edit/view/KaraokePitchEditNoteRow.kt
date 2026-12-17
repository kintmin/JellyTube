package com.kintmin.presentation.ui.karaoke_pitch_edit.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss_dot_sss
import kotlin.time.Duration.Companion.milliseconds

private val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

/** 69 가 A4 인 MIDI 번호를 "A4" 처럼 읽는다. */
internal fun noteName(midi: Int): String = "${NOTE_NAMES[midi.mod(12)]}${midi / 12 - 1}"

/** 지우기는 되돌릴 수 있어 묻지 않고, 음높이 버튼과 떨어뜨려 잘못 누르지 않게 한다. */
@Composable
fun KaraokePitchEditNoteRow(
    modifier: Modifier,
    selectedNote: PitchNote?,
    selectedCount: Int,
    canStepUp: Boolean,
    canStepDown: Boolean,
    canInsert: Boolean,
    onClickStepPitch: (semitones: Int) -> Unit,
    onClickDelete: () -> Unit,
    onClickInsert: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = screenHorizontalMargin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (selectedCount == 0) {
            Text(
                modifier = Modifier.weight(1f),
                text = "음표를 눌러 고릅니다. 빈 곳을 길게 누르면 더하고, 누른 채 끌면 여러 개를 고릅니다.",
                style = MaterialTheme.typography.bodySmall,
                color = JellyTubeTheme.colors.contentMuted,
            )
            OutlinedButton(
                onClick = onClickInsert,
                enabled = canInsert,
                colors = JellyTubeButtonColors.secondary(),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            ) {
                Icon(
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                )
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(text = "음표 추가")
            }
            return@Row
        }

        if (selectedNote != null) {
            Column {
                Text(
                    text = noteName(selectedNote.midi),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${selectedNote.startMs.milliseconds.to_hh_colon_mm_colon_ss_dot_sss()} ~ " +
                        selectedNote.endMs.milliseconds.to_hh_colon_mm_colon_ss_dot_sss(),
                    style = MaterialTheme.typography.labelSmall,
                    color = JellyTubeTheme.colors.contentMuted,
                )
            }
        } else {
            Text(
                text = "음표 ${selectedCount}개",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        FilledTonalIconButton(
            onClick = { onClickStepPitch(1) },
            enabled = canStepUp,
        ) {
            Icon(imageVector = Icons.Rounded.KeyboardArrowUp, contentDescription = "반음 올리기")
        }
        FilledTonalIconButton(
            onClick = { onClickStepPitch(-1) },
            enabled = canStepDown,
        ) {
            Icon(imageVector = Icons.Rounded.KeyboardArrowDown, contentDescription = "반음 내리기")
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(
            onClick = onClickDelete,
            colors = JellyTubeButtonColors.removal(),
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        ) {
            Icon(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                imageVector = Icons.Rounded.Delete,
                contentDescription = null,
            )
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(text = "지우기")
        }
    }
}

@Preview
@Composable
private fun KaraokePitchEditNoteRowPreview() {
    JellyTubeTheme {
        Column {
            KaraokePitchEditNoteRow(
                modifier = Modifier,
                selectedNote = PitchNote(12_300, 12_800, 64),
                selectedCount = 1,
                canStepUp = true,
                canStepDown = true,
                canInsert = true,
                onClickStepPitch = {},
                onClickDelete = {},
                onClickInsert = {},
            )
            KaraokePitchEditNoteRow(
                modifier = Modifier,
                selectedNote = null,
                selectedCount = 3,
                canStepUp = true,
                canStepDown = false,
                canInsert = true,
                onClickStepPitch = {},
                onClickDelete = {},
                onClickInsert = {},
            )
            KaraokePitchEditNoteRow(
                modifier = Modifier,
                selectedNote = null,
                selectedCount = 0,
                canStepUp = false,
                canStepDown = false,
                canInsert = true,
                onClickStepPitch = {},
                onClickDelete = {},
                onClickInsert = {},
            )
        }
    }
}
