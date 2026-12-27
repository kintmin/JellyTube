package com.kintmin.presentation.ui.ear_training.lesson.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.presentation.component.core.card.CardGrid
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.ChoiceText
import com.kintmin.presentation.ui.ear_training.common.PianoAnswerView
import com.kintmin.presentation.ui.ear_training.common.SoundCard
import com.kintmin.presentation.ui.ear_training.common.tonicName
import com.kintmin.presentation.ui.ear_training.lesson.LessonIntent
import com.kintmin.presentation.ui.ear_training.lesson.LessonSoundText
import com.kintmin.presentation.ui.ear_training.lesson.LessonUiState
import com.kintmin.presentation.ui.ear_training.lesson.soundTexts

private val CARD_MIN_WIDTH = 132.dp
private val KEYBOARD_HEIGHT = 200.dp

/** 더 높으면 아래 버튼이 건반의 이름을 가린다. */
private val LANDSCAPE_KEYBOARD_HEIGHT = 148.dp

internal val EarLesson.hasSounds: Boolean get() = questions is LessonQuestions.Pitches || soundTexts.isNotEmpty()

/** 풀기 전에 눌러서 견줘 듣는 소리나 건반. */
@Composable
internal fun LessonSoundsView(data: LessonUiState, sendIntent: (LessonIntent) -> Unit, modifier: Modifier = Modifier) {
    val questions = data.lesson.questions
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        if (questions is LessonQuestions.Pitches) {
            LessonKeyboard(questions = questions, data = data, sendIntent = sendIntent)
        } else {
            val (newSounds, learnedSounds) = data.lesson.soundTexts.withIndex().partition { it.value.isNew }
            SoundGroup(title = "새로 배우는 소리", sounds = newSounds, playingSound = data.playingSound, sendIntent = sendIntent)
            SoundGroup(title = "앞에서 배운 소리", sounds = learnedSounds, playingSound = data.playingSound, sendIntent = sendIntent)
        }
    }
}

@Composable
private fun SoundGroup(
    title: String,
    sounds: List<IndexedValue<LessonSoundText>>,
    playingSound: Int?,
    sendIntent: (LessonIntent) -> Unit,
) {
    if (sounds.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupTitle(title)
        CardGrid(items = sounds, minCardWidth = CARD_MIN_WIDTH) { (index, sound), modifier ->
            SoundCard(
                modifier = modifier,
                text = sound.text,
                isSounding = index == playingSound,
                onClick = { sendIntent(LessonIntent.OnClickSound(index)) },
            )
        }
    }
}

@Composable
private fun LessonKeyboard(questions: LessonQuestions.Pitches, data: LessonUiState, sendIntent: (LessonIntent) -> Unit) {
    val tonality = questions.tonality
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupTitle("건반으로 들어 보기")
        SoundCard(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            text = ChoiceText(name = "차례로 듣기", detail = "${tonality.tonicName}부터 위의 ${tonality.tonicName}까지"),
            isSounding = data.playingSound != null,
            onClick = { sendIntent(LessonIntent.OnClickSound(0)) },
        )
        PianoAnswerView(
            modifier = Modifier.fillMaxWidth().height(if (isLandscapeWindow()) LANDSCAPE_KEYBOARD_HEIGHT else KEYBOARD_HEIGHT),
            keyStateOf = { if (it in questions.keys) AnswerMark.IDLE else AnswerMark.EXCLUDED },
            enabled = true,
            onClickKey = { sendIntent(LessonIntent.OnClickKey(it)) },
            tonality = tonality,
            soundingKey = data.soundingKey,
        )
    }
}

@Composable
private fun GroupTitle(text: String) {
    Text(
        modifier = Modifier.semantics { heading() },
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = JellyTubeTheme.colors.contentMuted,
    )
}

@Preview
@Composable
private fun LessonSoundsViewPreview() {
    JellyTubeTheme { LessonSoundsView(data = LessonUiState(EarLesson.INTERVAL_FIFTH, playingSound = 2), sendIntent = {}) }
}

@Preview
@Composable
private fun SoundGroupPreview() {
    val sounds = EarLesson.CHORD_TRIAD.soundTexts.withIndex().toList()
    JellyTubeTheme { SoundGroup(title = "새로 배우는 소리", sounds = sounds, playingSound = 1, sendIntent = {}) }
}

@Preview
@Composable
private fun LessonKeyboardPreview() {
    val lesson = EarLesson.DEGREE_MAJOR
    JellyTubeTheme {
        LessonKeyboard(
            questions = lesson.questions as LessonQuestions.Pitches,
            data = LessonUiState(lesson, soundingKey = 4),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun GroupTitlePreview() {
    JellyTubeTheme { GroupTitle("새로 배우는 소리") }
}
