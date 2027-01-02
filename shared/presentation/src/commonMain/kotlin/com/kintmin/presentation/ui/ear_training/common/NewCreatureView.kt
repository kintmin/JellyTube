package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.rule.MeetingTimeline
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.presentation.animation.Appearing
import com.kintmin.presentation.animation.rememberPlayedSeconds
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.component.sea_creature.MeetingCreatureTank
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.layout.isLandscapeWindow
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

/** 새 바다가 번지기 시작하고 그 이름이 나오기까지. */
private const val SEA_NAME_DELAY = .15f

/**
 * 앞의 생물이 새로 만난 [creature] 로 바뀌는 것을 보여 주고, 이름과 소개글을 알린다. 시작할 때 [onStart] 로 낼 소리를 넘기고, 건너뛰면
 * [onSkip] 을 부른다. [onClickShare] 가 null 이면 공유할 수 없다.
 */
@Composable
internal fun NewCreatureView(
    creature: SeaCreature,
    onStart: (CueSound) -> Unit,
    onSkip: () -> Unit,
    onClickShare: (() -> Unit)?,
    onClickContinue: () -> Unit,
) {
    val timeline = remember(creature) { MeetingTimeline(creature) }
    var isSkipped by rememberSaveable { mutableStateOf(false) }
    val played = rememberPlayedSeconds(duration = timeline.endAt, isSkipped = isSkipped, onStart = { onStart(timeline.sound()) })
    val isEnded = played.hasPassed(timeline.endAt)
    BeatHaptics(timeline = timeline, isPlaying = !isEnded)
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = JellyTubeTheme.colors.overlayContent,
        bottomBar = {
            Appearing(isVisible = isEnded) {
                if (onClickShare == null) {
                    BottomActionBar { BottomActionButton(text = "계속", enabled = isEnded, onClick = onClickContinue) }
                } else {
                    WaterActionBar(
                        secondaryText = "공유하기",
                        onClickSecondary = { if (isEnded) onClickShare() },
                        primaryText = "계속",
                        onClickPrimary = { if (isEnded) onClickContinue() },
                    )
                }
            }
        },
    ) { innerPadding ->
        val isSideBySide = isLandscapeWindow()
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            MeetingCreatureTank(
                modifier = Modifier.fillMaxSize(),
                timeline = timeline,
                seconds = played,
                contentPadding = if (isSideBySide) {
                    PaddingValues(start = maxWidth * .04f, top = maxHeight * .24f, end = maxWidth * .54f, bottom = maxHeight * .24f)
                } else {
                    PaddingValues(start = maxWidth * .08f, top = maxHeight * .12f, end = maxWidth * .08f, bottom = maxHeight * .32f)
                },
            )
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            timeline.seaAt?.let { seaAt ->
                Appearing(
                    modifier = Modifier.fillMaxWidth(if (isSideBySide) .5f else 1f).padding(top = if (isSideBySide) 8.dp else 56.dp),
                    isVisible = played.hasPassed(seaAt + SEA_NAME_DELAY),
                ) { SeaNameView(creature.sea) }
            }
            Column(
                modifier = Modifier
                    .align(if (isSideBySide) Alignment.CenterEnd else Alignment.BottomCenter)
                    .fillMaxWidth(if (isSideBySide) .5f else 1f)
                    // 글자를 크게 키워도 위의 바다 이름까지 덮지 않고, 넘치는 글은 밀어 본다.
                    .heightIn(max = if (isSideBySide) maxHeight else maxHeight * .56f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Appearing(isVisible = played.hasPassed(timeline.nameAt)) { CreatureNameView(creature) }
                Appearing(modifier = Modifier.padding(top = 12.dp), isVisible = played.hasPassed(timeline.storyAt)) {
                    Text(text = creature.text.story, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                }
            }
            if (!isEnded) {
                TextButton(
                    modifier = Modifier.align(Alignment.TopEnd).heightIn(min = 48.dp),
                    colors = JellyTubeButtonColors.text(),
                    onClick = {
                        isSkipped = true
                        onSkip()
                    },
                ) { Text("건너뛰기") }
            }
        }
    }
}

/** [at] 초를 지났는지. 지나는 때에만 다시 구성된다. */
@Composable
private fun State<Float>.hasPassed(at: Float): Boolean = remember(at) { derivedStateOf { value >= at } }.value

/** 박마다 짧게, 나타나는 순간 길게 기기를 울린다. */
@Composable
private fun BeatHaptics(timeline: MeetingTimeline, isPlaying: Boolean) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(timeline, isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        val beats = timeline.beats.map { it to HapticFeedbackType.SegmentTick } + (timeline.burstAt to HapticFeedbackType.LongPress)
        beats.fold(0f) { before, (at, type) ->
            delay((at - before).toDouble().seconds)
            haptic.performHapticFeedback(type)
            at
        }
    }
}

@Preview
@Composable
private fun NewCreatureViewPreview() {
    JellyTubeTheme {
        NewCreatureView(creature = SeaCreature.SPINY_LOBSTER, onStart = {}, onSkip = {}, onClickShare = {}, onClickContinue = {})
    }
}
