package com.kintmin.presentation.ui.ear_training.pitch_test

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.extension.label
import com.kintmin.presentation.ui.ear_training.guide
import com.kintmin.presentation.ui.ear_training.pitch_test.PitchTestUiState.Phase

/** 지금 무엇을 할 차례인지, 채점했으면 어떻게 됐는지. */
@Composable
internal fun PitchTestStatusView(data: PitchTestUiState, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {
                // 문제를 들려주는 동안 바뀌는 제목까지 읽으면 맞힐 음과 겹친다.
                if (data.phase == Phase.GRADED) liveRegion = LiveRegionMode.Polite
            },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (data.phase == Phase.GRADED) {
                Icon(
                    modifier = Modifier.size(28.dp),
                    imageVector = if (data.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                    contentDescription = null,
                    tint = if (data.isCorrect) MaterialTheme.colorScheme.tertiary else JellyTubeTheme.colors.destructiveContent,
                )
            }
            Text(text = data.title, style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            text = data.description,
            style = MaterialTheme.typography.bodyLarge,
            color = JellyTubeTheme.colors.contentSubtle,
        )
    }
}

private val PitchTestUiState.title: String
    get() = when (phase) {
        Phase.READY -> "잘 들어 보세요"
        Phase.ANSWERING -> when {
            sounding?.isLeadIn == true -> "도를 기억하세요"
            test.isChord -> "어떤 음들이 울렸나요?"
            else -> "어떤 음이었나요?"
        }

        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

private val PitchTestUiState.description: String
    get() = when (phase) {
        Phase.READY -> test.guide
        Phase.ANSWERING -> {
            val count = if (test.isChord) "음 ${test.noteCount}개 중 ${chosenKeys.size}개를 골랐습니다. 다시 누르면 빠집니다.\n" else ""
            "${count}건반 소리는 답을 확인한 뒤에 납니다."
        }

        Phase.GRADED -> {
            val result = if (isCorrect) {
                "정답: ${question.answer.names}"
            } else {
                "정답: ${question.answer.names}\n고른 답: ${chosenKeys.names}"
            }
            "$result\n건반을 눌러 소리를 견줘 보세요."
        }
    }

private val Set<Int>.names: String get() = sorted().joinToString { PitchName.COMMON[it].label }

@Preview
@Composable
private fun PitchTestStatusViewPreview() {
    val question = PitchQuestion(PitchTest.RELATIVE_CHORD, doMidi = 60, midis = listOf(62, 65, 69))
    JellyTubeTheme {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            PitchTestStatusView(data = PitchTestUiState(question))
            PitchTestStatusView(data = PitchTestUiState(question, phase = Phase.ANSWERING, chosenKeys = setOf(2)))
            PitchTestStatusView(
                data = PitchTestUiState(question, phase = Phase.GRADED, chosenKeys = setOf(2, 4, 9)),
            )
        }
    }
}
