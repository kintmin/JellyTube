package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.color.DISABLED_CONTENT_ALPHA
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.component.piano.PianoKeyLayout
import com.kintmin.presentation.component.piano.isWhiteKey
import com.kintmin.presentation.component.piano.pianoBlackKey
import com.kintmin.presentation.component.piano.pianoDisabledBlackKey
import com.kintmin.presentation.component.piano.pianoDisabledWhiteKey
import com.kintmin.presentation.component.piano.pianoPressedKey
import com.kintmin.presentation.component.piano.pianoWhiteKey
import com.kintmin.presentation.component.piano.pianoWrongKey
import com.kintmin.presentation.extension.label

private const val BLACK_KEY_HEIGHT_RATIO = 0.6f
private val KEY_GAP = 2.dp

/** 검은건반은 그려진 것보다 양옆으로 이만큼 더 눌린다. */
private val BLACK_KEY_TOUCH_MARGIN = 4.dp

/** 더 키우면 이름이 건반 밖으로 나간다. 검은건반은 좁아 키울 자리가 없다. */
private const val MAX_WHITE_LABEL_FONT_SCALE = 1.3f
private const val MAX_BLACK_LABEL_FONT_SCALE = 1f

/** 답을 고르는 한 옥타브 건반. 높이는 [modifier] 가 정한다. */
@Composable
internal fun PianoAnswerView(
    keyStateOf: (Int) -> PianoKeyState,
    enabled: Boolean,
    onClickKey: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .alpha(if (enabled) 1f else DISABLED_CONTENT_ALPHA)
            .semantics { isTraversalGroup = true },
    ) {
        val keys = PianoKeyLayout(range = 0 until SEMITONES_PER_OCTAVE, width = maxWidth.value)
        val blackHeight = maxHeight * BLACK_KEY_HEIGHT_RATIO
        // 나중에 놓은 것이 터치를 먼저 받으므로 검은건반을 뒤에 놓는다.
        (keys.whites + keys.blacks).forEach { key ->
            val isWhite = key.isWhiteKey
            val touchMargin = if (isWhite) 0.dp else BLACK_KEY_TOUCH_MARGIN
            val width = (if (isWhite) keys.whiteWidth else keys.blackWidth).dp + touchMargin * 2
            PianoAnswerKey(
                modifier = Modifier
                    .offset(x = keys.centerOf(key).dp - width / 2)
                    .width(width)
                    .then(if (isWhite) Modifier.fillMaxHeight() else Modifier.height(blackHeight)),
                key = key,
                state = keyStateOf(key),
                enabled = enabled,
                horizontalPadding = if (isWhite) KEY_GAP / 2 else touchMargin,
                onClick = { onClickKey(key) },
            )
        }
    }
}

@Composable
private fun PianoAnswerKey(
    key: Int,
    state: PianoKeyState,
    enabled: Boolean,
    horizontalPadding: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = PitchName.COMMON[key].label
    val fill = when (state) {
        PianoKeyState.IDLE -> if (key.isWhiteKey) pianoWhiteKey else pianoBlackKey
        PianoKeyState.CHOSEN, PianoKeyState.HIT, PianoKeyState.MISSED -> pianoPressedKey
        PianoKeyState.WRONG -> pianoWrongKey
        PianoKeyState.EXCLUDED -> if (key.isWhiteKey) pianoDisabledWhiteKey else pianoDisabledBlackKey
    }
    val isDark = state == PianoKeyState.WRONG || state == PianoKeyState.IDLE && !key.isWhiteKey
    val content = if (isDark) pianoWhiteKey else pianoBlackKey
    val shape = MaterialTheme.shapes.extraSmall
    Box(
        modifier = modifier
            .semantics {
                contentDescription = name
                selected = state == PianoKeyState.CHOSEN || state == PianoKeyState.HIT || state == PianoKeyState.WRONG
                state.description?.let { stateDescription = it }
                traversalIndex = key.toFloat()
            }
            .clickable(enabled = enabled && state != PianoKeyState.EXCLUDED, role = Role.Button, onClick = onClick)
            .padding(horizontal = horizontalPadding),
    ) {
        // 테두리를 남기지 않으면 눌린 검은건반이 옆의 눌린 흰건반과 한 덩어리로 보인다.
        val border = if (key.isWhiteKey) 0.dp else KEY_GAP
        Box(modifier = Modifier.fillMaxSize().clip(shape).background(pianoBlackKey).padding(start = border, end = border, bottom = border)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(fill)
                    .padding(bottom = 8.dp)
                    .clearAndSetSemantics {},
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val mark = when (state) {
                    PianoKeyState.HIT -> Icons.Rounded.Check
                    PianoKeyState.WRONG -> Icons.Rounded.Close
                    else -> null
                }
                if (mark != null) {
                    Icon(modifier = Modifier.size(20.dp), imageVector = mark, contentDescription = null, tint = content)
                }
                if (state != PianoKeyState.EXCLUDED) {
                    val density = LocalDensity.current
                    val maxFontScale = if (key.isWhiteKey) MAX_WHITE_LABEL_FONT_SCALE else MAX_BLACK_LABEL_FONT_SCALE
                    val labelDensity = Density(density.density, density.fontScale.coerceAtMost(maxFontScale))
                    CompositionLocalProvider(LocalDensity provides labelDensity) {
                        Text(
                            text = name,
                            style = if (key.isWhiteKey) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
                            color = content,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

private val PianoKeyState.description: String?
    get() = when (this) {
        PianoKeyState.IDLE, PianoKeyState.CHOSEN -> null
        PianoKeyState.HIT -> "맞힌 음"
        PianoKeyState.MISSED -> "놓친 정답"
        PianoKeyState.WRONG -> "틀린 답"
        PianoKeyState.EXCLUDED -> "나오지 않는 음"
    }

@Preview
@Composable
private fun PianoAnswerViewPreview() {
    JellyTubeTheme {
        PianoAnswerView(
            modifier = Modifier.fillMaxWidth().height(220.dp),
            keyStateOf = {
                when (it) {
                    2 -> PianoKeyState.HIT
                    3 -> PianoKeyState.WRONG
                    5 -> PianoKeyState.MISSED
                    else -> PianoKeyState.IDLE
                }
            },
            enabled = true,
            onClickKey = {},
        )
    }
}
