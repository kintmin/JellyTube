package com.kintmin.presentation.ui.ear_training.training.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarLessonTrack
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.rule.CHOICE_EXAM_STAGES
import com.kintmin.presentation.ui.ear_training.choice_exam_run.choiceExamNameOf
import com.kintmin.presentation.ui.ear_training.training.LessonMark
import com.kintmin.presentation.ui.ear_training.training.label
import com.kintmin.presentation.ui.ear_training.training.lessonMarksOf
import com.kintmin.presentation.ui.ear_training.training.passedTextOf
import com.kintmin.presentation.ui.ear_training.training.rcmRangeOf
import com.kintmin.presentation.ui.ear_training.training.stageNameOf

private val ROW_HEIGHT = 52.dp
private val TRACK_COLUMN_WIDTH = 72.dp
private const val SQUARES_IN_LINE = 3

/** 갈래마다 한 줄, 수준마다 한 칸인 과정표. 줄을 누르면 그 갈래의 과가, 맨 아랫줄의 칸을 누르면 그 수준의 시험이 열린다. */
@Composable
internal fun CourseTableView(
    progresses: Map<EarLesson, LessonProgress>,
    examBests: Map<Int, Int>,
    onClickTrack: (EarLessonTrack) -> Unit,
    onClickExam: (stage: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 글자를 키우면 갈래의 이름이 칸을 넘는다.
    val trackColumnWidth = TRACK_COLUMN_WIDTH * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Column(modifier = modifier) {
        StageHeaderRow(trackColumnWidth)
        EarLessonTrack.entries.forEach { track ->
            HorizontalDivider()
            TrackRow(
                track = track,
                marks = lessonMarksOf(track, progresses),
                trackColumnWidth = trackColumnWidth,
                onClick = { onClickTrack(track) },
            )
        }
        HorizontalDivider()
        ExamRow(bests = examBests, trackColumnWidth = trackColumnWidth, onClick = onClickExam)
    }
}

@Composable
private fun StageHeaderRow(trackColumnWidth: Dp) {
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
        HeaderNote(modifier = Modifier.width(trackColumnWidth), text = "RCM 단계")
        CHOICE_EXAM_STAGES.forEach { stage ->
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = stageNameOf(stage), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                HeaderNote(text = rcmRangeOf(stage))
            }
        }
    }
}

@Composable
private fun HeaderNote(text: String, modifier: Modifier = Modifier) = Text(
    modifier = modifier,
    text = text,
    style = MaterialTheme.typography.labelSmall,
    color = JellyTubeTheme.colors.contentMuted,
    maxLines = 1,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackRow(track: EarLessonTrack, marks: Map<EarLesson, LessonMark>, trackColumnWidth: Dp, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "${track.label}, ${passedTextOf(marks.values)}" }
            .heightIn(min = ROW_HEIGHT)
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.width(trackColumnWidth), verticalAlignment = Alignment.CenterVertically) {
            Text(text = track.label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Icon(
                modifier = Modifier.size(18.dp),
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = JellyTubeTheme.colors.contentMuted,
            )
        }
        CHOICE_EXAM_STAGES.forEach { stage ->
            TableCell {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    maxItemsInEachRow = SQUARES_IN_LINE,
                ) {
                    marks.forEach { (lesson, mark) -> if (lesson.stage == stage) LessonMarkSquare(mark) }
                }
            }
        }
    }
}

@Composable
private fun ExamRow(bests: Map<Int, Int>, trackColumnWidth: Dp, onClick: (stage: Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(modifier = Modifier.width(trackColumnWidth), text = "시험", style = MaterialTheme.typography.titleMedium, maxLines = 1)
        CHOICE_EXAM_STAGES.forEach { stage ->
            val best = bests[stage]
            TableCell(
                modifier = Modifier.clickable(role = Role.Button) { onClick(stage) }.semantics {
                    contentDescription = listOfNotNull(choiceExamNameOf(stage), best?.let { "최고 ${it}점" }).joinToString()
                },
            ) {
                if (best == null) {
                    Icon(
                        modifier = Modifier.size(20.dp),
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = JellyTubeTheme.colors.contentSubtle,
                    )
                } else {
                    Text(
                        modifier = Modifier.clearAndSetSemantics {},
                        text = "${best}점",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.TableCell(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    Box(modifier = Modifier.weight(1f).then(modifier).heightIn(min = ROW_HEIGHT), contentAlignment = Alignment.Center) { content() }

private val previewProgresses = mapOf(
    EarLesson.INTERVAL_THIRD to LessonProgress(passedAtMillis = 0, reviewCount = 0, daysUntilReview = 0),
    EarLesson.CHORD_TRIAD to LessonProgress(passedAtMillis = 1, reviewCount = 1, daysUntilReview = 3),
)

@Preview
@Composable
private fun CourseTableViewPreview() {
    JellyTubeTheme { CourseTableView(progresses = previewProgresses, examBests = mapOf(1 to 87), onClickTrack = {}, onClickExam = {}) }
}

@Preview
@Composable
private fun StageHeaderRowPreview() {
    JellyTubeTheme { StageHeaderRow(trackColumnWidth = TRACK_COLUMN_WIDTH) }
}

@Preview
@Composable
private fun HeaderNotePreview() {
    JellyTubeTheme { HeaderNote(text = "RCM 단계") }
}

@Preview
@Composable
private fun TrackRowPreview() {
    JellyTubeTheme {
        TrackRow(
            track = EarLessonTrack.HARMONY,
            marks = lessonMarksOf(EarLessonTrack.HARMONY, previewProgresses),
            trackColumnWidth = TRACK_COLUMN_WIDTH,
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun ExamRowPreview() {
    JellyTubeTheme { ExamRow(bests = mapOf(1 to 87), trackColumnWidth = TRACK_COLUMN_WIDTH, onClick = {}) }
}

@Preview
@Composable
private fun TableCellPreview() {
    JellyTubeTheme { Row { TableCell { LessonMarkSquare(LessonMark.NEXT) } } }
}
