package com.kintmin.presentation.ui.ear_training.custom_practice_edit.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.audio_media.rule.AudioMediaTextLimit
import com.kintmin.domain.common.flattenNewlines
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.rule.CUSTOM_PRACTICE_KINDS
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.presentation.component.core.OptionChip
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.text_field.UnderlineTextField
import com.kintmin.presentation.ui.ear_training.common.label
import com.kintmin.presentation.ui.ear_training.custom_practice_edit.CustomPracticeDraft
import com.kintmin.presentation.ui.ear_training.custom_practice_edit.CustomPracticeEditIntent
import com.kintmin.presentation.ui.ear_training.practice_room.listenLimitLabelOf
import com.kintmin.presentation.ui.ear_training.practice_room.playingLabel
import com.kintmin.presentation.ui.ear_training.training.choiceTexts

/** 연습의 이름, 묻는 소리와 푸는 조건을 고른다. */
@Composable
internal fun PracticeOptionsView(draft: CustomPracticeDraft, sendIntent: (CustomPracticeEditIntent) -> Unit) {
    UnderlineTextField(
        modifier = Modifier.padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
        label = "이름",
        value = draft.name,
        onValueChange = { sendIntent(CustomPracticeEditIntent.OnChangeName(it.flattenNewlines())) },
        textStyle = MaterialTheme.typography.titleMedium,
        placeholder = "이름 입력",
        singleLine = false,
        maxLength = AudioMediaTextLimit.MAX_NAME_LENGTH,
        errorMessage = if (draft.name.isBlank()) "이름을 입력해 주세요" else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
    )
    OptionSection(title = "종류") {
        OptionChips(
            options = CUSTOM_PRACTICE_KINDS,
            selected = draft.kind,
            labelOf = { it.label },
            onSelect = { sendIntent(CustomPracticeEditIntent.OnSelectKind(it)) },
        )
    }
    val questions = draft.kind.questions
    OptionSection(
        title = "묻는 소리 ${draft.names.size}개",
        errorMessage = if (draft.hasEnoughSounds) null else "묻는 소리를 두 개 이상 고르세요",
    ) {
        questions.choiceNames.orEmpty().zip(questions.choiceTexts).forEach { (name, text) ->
            OptionChip(
                label = text.name,
                isSelected = name in draft.names,
                onClick = { sendIntent(CustomPracticeEditIntent.OnToggleSound(name)) },
            )
        }
    }
    if (draft.kind == SoundKind.INTERVAL) {
        OptionSection(title = "들려주는 방식") {
            OptionChips(
                options = EarTestLevel.entries,
                selected = draft.level,
                labelOf = { it.playingLabel },
                onSelect = { sendIntent(CustomPracticeEditIntent.OnSelectLevel(it)) },
            )
        }
    }
    OptionSection(title = "한 문제를 듣는 횟수") {
        OptionChips(
            options = CustomPracticeDraft.LISTEN_LIMITS,
            selected = draft.listenLimit,
            labelOf = ::listenLimitLabelOf,
            onSelect = { sendIntent(CustomPracticeEditIntent.OnSelectListenLimit(it)) },
        )
    }
    OptionSection(title = "문제 수") {
        OptionChips(
            options = CustomPracticeDraft.QUESTION_COUNTS,
            selected = draft.questionCount,
            labelOf = { "${it}문제" },
            onSelect = { sendIntent(CustomPracticeEditIntent.OnSelectQuestionCount(it)) },
        )
    }
}

@Composable
private fun OptionSection(title: String, errorMessage: String? = null, chips: @Composable () -> Unit) {
    SectionHeader(text = title)
    if (errorMessage != null) {
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin),
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.destructiveContent,
        )
    }
    FlowRow(
        modifier = Modifier.padding(horizontal = screenHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { chips() }
}

@Preview
@Composable
private fun PracticeOptionsViewPreview() {
    JellyTubeTheme { Column { PracticeOptionsView(draft = CustomPracticeDraft(name = "연습 1"), sendIntent = {}) } }
}

@Preview
@Composable
private fun OptionSectionPreview() {
    JellyTubeTheme {
        Column {
            OptionSection(title = "묻는 소리 1개", errorMessage = "묻는 소리를 두 개 이상 고르세요") {
                OptionChip(label = "완전5도", isSelected = true, onClick = {})
            }
        }
    }
}
