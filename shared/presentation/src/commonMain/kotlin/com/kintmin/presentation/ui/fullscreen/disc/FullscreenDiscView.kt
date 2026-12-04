package com.kintmin.presentation.ui.fullscreen.disc

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.vinylDisc
import com.kintmin.presentation.ui.common.AudioArtwork
import com.kintmin.presentation.ui.fullscreen.FullscreenTrackUiState
import com.kintmin.presentation.ui.fullscreen.glass.GlassPlateRegistry
import com.kintmin.presentation.ui.fullscreen.glass.rememberGlassPlateRegistry
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** 화면 높이 대비 음반 지름. 위아래가 살짝 잘려 화면 밖으로 이어지는 원으로 보인다. */
private const val DISC_DIAMETER_RATIO = 1.03f
/** 음반 지름 중 화면 밖으로 나가는 쪽의 몫. 왼쪽 40% 남짓만 보인다. */
private const val DISC_OFFSCREEN_RATIO = 0.6f
private const val ARTWORK_RATIO = 0.78f
/** 이웃 곡 이름 사이의 세로 간격(음반 지름 대비). */
private const val TRACK_STEP_RATIO = 0.155f
/** 이만큼 끌 때마다 한 곡씩 넘어간다. */
private val DRAG_STEP = 48.dp
/** 곡 이름이 음반 가장자리에 걸치는 폭. */
private val LABEL_OVERLAP = 40.dp
/** 곡 이름이 음반 왼쪽 가장자리 밖으로 뻗는 최대 길이. */
private val LABEL_REACH = 150.dp
private const val DEGREES_PER_TRACK = 36f
private const val VISIBLE_NEIGHBORS = 2

/**
 * 가장자리에 반쯤 걸친 음반과 그 원호를 따라 늘어선 곡 이름. 위아래로 끌면 고르기만 하고 손을 떼면
 * 그 곡을 튼다. 끄는 몸짓을 모르는 사람을 위해 곡 이름을 눌러도 튼다.
 */
@Composable
fun FullscreenDiscView(
    tracks: List<FullscreenTrackUiState>,
    currentIndex: Int,
    glassRegistry: GlassPlateRegistry,
    onSelectTrack: (mediaId: Int) -> Unit,
    onInteract: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var browse by remember { mutableIntStateOf(0) }
    var dragged by remember { mutableFloatStateOf(0f) }
    val stepPx = with(LocalDensity.current) { DRAG_STEP.toPx() }
    val focus = (currentIndex + browse).coerceIn(-1, tracks.lastIndex)
    val angle by animateFloatAsState(targetValue = focus * DEGREES_PER_TRACK)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val diameter = maxHeight * DISC_DIAMETER_RATIO
        val centerX = maxWidth + diameter * (DISC_OFFSCREEN_RATIO - 0.5f)
        val centerY = maxHeight / 2

        Box(
            modifier = Modifier
                .offset(x = centerX - diameter / 2, y = centerY - diameter / 2)
                .size(diameter)
                .rotate(angle)
                .clip(CircleShape)
                .background(vinylDisc),
            contentAlignment = Alignment.Center,
        ) {
            AudioArtwork(
                imageFileFullPath = tracks.getOrNull(currentIndex)?.artworkPath,
                modifier = Modifier.size(diameter * ARTWORK_RATIO).clip(CircleShape),
                placeholderIconSize = 48.dp,
            )
            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(vinylDisc))
        }

        // 끄는 자리는 음반과 곡 이름이 있는 오른쪽뿐이다. 화면 전체를 덮으면 빈 곳 누르기를 가로챈다.
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(maxWidth - (centerX - diameter / 2 - LABEL_REACH))
                .pointerInput(tracks, currentIndex) {
                    detectVerticalDragGestures(
                        onDragStart = { dragged = 0f },
                        onVerticalDrag = { change, dy ->
                            change.consume()
                            onInteract()
                            dragged += dy
                            // 위로 끌면 다음 곡이다.
                            browse = (-dragged / stepPx).roundToInt()
                                .coerceIn(-currentIndex, tracks.lastIndex - currentIndex)
                        },
                        onDragEnd = {
                            val target = tracks.getOrNull(currentIndex + browse)
                            if (browse != 0 && target != null) onSelectTrack(target.mediaId)
                            browse = 0
                        },
                        onDragCancel = { browse = 0 },
                    )
                },
        )

        val radiusPx = with(density) { (diameter / 2).toPx() }
        val centerXPx = with(density) { centerX.toPx() }
        val centerYPx = with(density) { centerY.toPx() }
        val stepYPx = radiusPx * 2 * TRACK_STEP_RATIO
        val overlapPx = with(density) { LABEL_OVERLAP.toPx() }

        for (k in -VISIBLE_NEIGHBORS..VISIBLE_NEIGHBORS) {
            val track = tracks.getOrNull(focus + k) ?: continue
            val dy = k * stepYPx
            val edgeX = centerXPx - sqrt((radiusPx * radiusPx - dy * dy).coerceAtLeast(0f))
            FullscreenTrackLabelView(
                track = track,
                distance = abs(k),
                glassRegistry = glassRegistry,
                onClick = { onSelectTrack(track.mediaId) },
                modifier = Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place(
                            x = (edgeX + overlapPx - placeable.width).roundToInt(),
                            y = (centerYPx + dy - placeable.height / 2f).roundToInt(),
                        )
                    }
                },
            )
        }
    }
}

@Preview
@Composable
private fun FullscreenDiscViewPreview() {
    JellyTubeTheme {
        FullscreenDiscView(
            tracks = (1..6).map { FullscreenTrackUiState(it, "비 오는 날의 노래 $it", "아티스트 $it", null) },
            currentIndex = 2,
            glassRegistry = rememberGlassPlateRegistry(),
            onSelectTrack = {},
            onInteract = {},
        )
    }
}
