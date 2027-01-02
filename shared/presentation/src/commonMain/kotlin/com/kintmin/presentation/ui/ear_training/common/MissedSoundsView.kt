package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.melody_studio.model.MelodyScore

/** 이번에 틀린 소리. 한 줄이 한 문제이고, 정답과 고른 답을 견줘 듣는다. */
@Composable
internal fun MissedSoundsView(
    title: String,
    misses: List<MissedSounds>,
    playing: MissedSound?,
    onClickSound: (MissedSound) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
            text = title,
            style = MaterialTheme.typography.titleMedium,
        )
        misses.forEach { miss ->
            Row(modifier = Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(miss.answer, miss.chosen).forEach { sound ->
                    MissedSoundButton(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        text = sound.text,
                        isAnswer = sound === miss.answer,
                        isPlaying = sound == playing,
                        onClick = { onClickSound(sound) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MissedSoundButton(text: String, isAnswer: Boolean, isPlaying: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = JellyTubeTheme.colors
    Surface(
        modifier = modifier.semantics {
            contentDescription = "${if (isAnswer) "정답" else "고른 답"} $text, 듣기"
            if (isPlaying) stateDescription = "재생 중, 누르면 멈춤"
        },
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = Color.Transparent,
        contentColor = colors.overlayContent,
        border = if (isPlaying) BorderStroke(3.dp, colors.overlayContent) else BorderStroke(1.dp, colors.overlayContentMuted),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(6.dp).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                modifier = Modifier.size(18.dp),
                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = null,
            )
            Text(
                modifier = Modifier.weight(1f),
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(lineBreak = LineBreak.Heading),
            )
            Icon(
                modifier = Modifier.size(16.dp),
                imageVector = if (isAnswer) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                tint = if (isAnswer) MaterialTheme.colorScheme.tertiary else colors.destructiveContent,
            )
        }
    }
}

/** 틀린 소리가 오답노트에 모였다고 알리고, [button] 으로 거기로 잇는다. */
@Composable
internal fun NotedRow(modifier: Modifier = Modifier, button: @Composable () -> Unit) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(modifier = Modifier.size(20.dp), imageVector = Icons.Rounded.EditNote, contentDescription = null)
        Text(modifier = Modifier.weight(1f), text = "오답노트에 담았습니다", style = MaterialTheme.typography.bodyMedium)
        button()
    }
}

internal val previewMissedSounds = EarTestSound(MelodyScore(), leadInMs = 0).let { silence ->
    MissedSounds(answer = MissedSound("높이 뛰었다", silence), chosen = MissedSound("살짝 뛰었다", silence))
}

@Preview
@Composable
private fun MissedSoundsViewPreview() {
    JellyTubeTheme {
        MissedSoundsView(title = "이번 판에서 틀린 소리", misses = listOf(previewMissedSounds), playing = null, onClickSound = {})
    }
}

@Preview
@Composable
private fun MissedSoundButtonPreview() {
    JellyTubeTheme { MissedSoundButton(text = "높이 뛰었다", isAnswer = true, isPlaying = true, onClick = {}) }
}

@Preview
@Composable
private fun NotedRowPreview() {
    JellyTubeTheme { NotedRow { OutlinedButton(colors = JellyTubeButtonColors.secondary(), onClick = {}) { Text("풀어 보기") } } }
}
