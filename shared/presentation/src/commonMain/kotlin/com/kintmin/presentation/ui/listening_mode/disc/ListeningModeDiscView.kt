package com.kintmin.presentation.ui.listening_mode.disc

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import com.kintmin.presentation.component.artwork.AudioArtwork
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.listening_mode.ListeningModeTrackUiState
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlateRegistry
import com.kintmin.presentation.ui.listening_mode.glass.rememberGlassPlateRegistry
import com.kintmin.presentation.ui.listening_mode.vinylDisc
import com.kintmin.presentation.ui.listening_mode.vinylRim
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** 화면 높이 대비 음반 지름. 위아래가 살짝 잘려 화면 밖으로 이어지는 원으로 보인다. */
private const val DISC_DIAMETER_RATIO = 1.03f
/** 세로로 긴 화면에서는 높이를 따르면 음반이 화면 대부분을 덮는다. 너비로도 제한한다. */
private const val DISC_MAX_WIDTH_RATIO = 0.55f
/** 음반 지름 중 화면 밖으로 나가는 쪽의 몫. */
private const val DISC_OFFSCREEN_RATIO = 0.6f
private const val ARTWORK_RATIO = 0.78f
/** 곡 이름 판 사이의 틈. 안쪽부터 [VISIBLE_NEIGHBORS] 개이고 멀수록 조금씩 벌어진다. */
private val LABEL_GAPS = listOf(16.dp, 24.dp)
/** 곡 이름 판의 간격을 아직 재지 못했을 때 한 곡을 넘기는 끌기 거리. */
private val DRAG_STEP = 48.dp
/** 곡 이름이 음반 가장자리에 걸치는 폭. */
private val LABEL_OVERLAP = 40.dp
/** 곡 이름이 음반 왼쪽 가장자리 밖으로 뻗는 최대 길이. */
private val LABEL_REACH = 150.dp
private const val DEGREES_PER_TRACK = 36f
private const val VISIBLE_NEIGHBORS = 2
/** 재생 중에 음반이 한 바퀴 도는 데 걸리는 시간. 켜 두고 보는 화면이라 시선을 끌지 않을 만큼 느리다. */
private const val SPIN_MILLIS_PER_TURN = 20_000

@Composable
fun ListeningModeDiscView(
    tracks: List<ListeningModeTrackUiState>,
    currentIndex: Int,
    isPlaying: Boolean,
    isInteractive: Boolean,
    glassRegistry: GlassPlateRegistry,
    onSelectTrack: (mediaId: Int) -> Unit,
    onTap: () -> Unit,
    onInteract: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var browse by remember { mutableIntStateOf(0) }
    var dragged by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val latestTracks by rememberUpdatedState(tracks)
    val latestCurrent by rememberUpdatedState(currentIndex)
    val latestOnSelect by rememberUpdatedState(onSelectTrack)
    val latestOnInteract by rememberUpdatedState(onInteract)
    val latestOnTap by rememberUpdatedState(onTap)
    // 한 곡을 넘기는 끌기 거리는 배치에서 잰 판 간격이다. 배치 중에 쓰므로 상태로 두지 않는다.
    val stepPx = remember { floatArrayOf(0f) }
    val fallbackStepPx = with(LocalDensity.current) { DRAG_STEP.toPx() }
    val focus = (currentIndex + browse).coerceIn(-1, tracks.lastIndex)
    val stepAngle = animateFloatAsState(targetValue = focus * DEGREES_PER_TRACK)
    val spin = remember { Animatable(0f) }
    // 손으로 돌리는 동안에는 멈춘다. 효과가 취소되면 돌던 자리에서 선다.
    LaunchedEffect(isPlaying, isDragging) {
        if (!isPlaying || isDragging) return@LaunchedEffect
        while (true) {
            spin.snapTo(spin.value % 360f)
            spin.animateTo(spin.value + 360f, tween(SPIN_MILLIS_PER_TURN, easing = LinearEasing))
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val diameter = min(maxHeight * DISC_DIAMETER_RATIO, maxWidth * DISC_MAX_WIDTH_RATIO)
        val radius = diameter / 2
        val centerX = maxWidth + diameter * (DISC_OFFSCREEN_RATIO - 0.5f)
        val zoneLeft = max(0.dp, centerX - radius - LABEL_REACH)
        val height = maxHeight

        // 끄는 자리는 음반과 곡 이름이 있는 오른쪽뿐이다. 곡 이름을 이 안의 자식으로 두어야 이름 위에서
        // 시작한 끌기도 여기로 온다.
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(maxWidth - zoneLeft)
                // 배치 편집 중에는 터치 자리를 아예 두지 않는다. 일찍 돌아오는 pointerInput 도 터치를 받는
                // 맨 위가 되어 이 자리의 끌기가 표지 맞추기로 가지 못한다.
                .then(if (!isInteractive) Modifier else Modifier.pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragged = 0f
                            isDragging = true
                        },
                        onVerticalDrag = { change, dy ->
                            change.consume()
                            latestOnInteract()
                            dragged += dy
                            // 위로 끌면 다음 곡이다.
                            browse = browseOffset(
                                steps = -dragged / (stepPx[0].takeIf { it > 0f } ?: fallbackStepPx),
                                current = latestCurrent,
                                lastIndex = latestTracks.lastIndex,
                            )
                        },
                        onDragEnd = {
                            val target = latestTracks.getOrNull(latestCurrent + browse)
                            if (browse != 0 && target != null) latestOnSelect(target.mediaId)
                            browse = 0
                            isDragging = false
                        },
                        onDragCancel = {
                            browse = 0
                            isDragging = false
                        },
                    )
                }.pointerInput(Unit) {
                    // 이 자리가 터치를 받는 맨 위라 아래의 빈 곳 누르기가 오지 않는다. 같은 일을 여기서 한다.
                    detectTapGestures(onTap = { latestOnTap() })
                }),
        ) {
            val discLeft = centerX - radius - zoneLeft
            Box(
                modifier = Modifier
                    // 음반은 이 영역보다 크다. size 는 부모 제약에 눌려 원이 찌그러지므로 고정 크기로 재서 놓는다.
                    .layout { measurable, constraints ->
                        val side = diameter.roundToPx()
                        val placeable = measurable.measure(Constraints.fixed(side, side))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(discLeft.roundToPx(), (height / 2 - radius).roundToPx())
                        }
                    }
                    .vinylSurface(labelRatio = ARTWORK_RATIO),
                contentAlignment = Alignment.Center,
            ) {
                // 홈과 빛 반사는 돌려도 같아 보이므로 곡 그림만 돌린다.
                Box(
                    modifier = Modifier
                        .size(diameter * ARTWORK_RATIO)
                        .graphicsLayer { rotationZ = stepAngle.value + spin.value },
                    contentAlignment = Alignment.Center,
                ) {
                    AudioArtwork(
                        imageFileFullPath = tracks.getOrNull(currentIndex)?.artworkPath,
                        modifier = Modifier.matchParentSize().clip(CircleShape).border(2.dp, vinylRim, CircleShape),
                        placeholderIconSize = 48.dp,
                    )
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(vinylDisc))
                }
            }

            val radiusPx = with(density) { radius.toPx() }
            val centerXPx = with(density) { (discLeft + radius).toPx() }
            val centerYPx = with(density) { (height / 2).toPx() }
            val overlapPx = with(density) { LABEL_OVERLAP.toPx() }
            val gapsPx = with(density) { LABEL_GAPS.map { it.toPx() } }
            val labels = (-VISIBLE_NEIGHBORS..VISIBLE_NEIGHBORS).mapNotNull { k ->
                tracks.getOrNull(focus + k)?.let { k to it }
            }

            Layout(
                content = {
                    labels.forEach { (k, track) ->
                        ListeningModeTrackLabelView(
                            track = track,
                            distance = abs(k),
                            glassRegistry = glassRegistry,
                            onClick = if (isInteractive) ({ onSelectTrack(track.mediaId) }) else null,
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
            ) { measurables, constraints ->
                val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
                val offsets = trackLabelCenterOffsets(
                    heights = labels.indices.associate { i -> labels[i].first to placeables[i].height },
                    gaps = gapsPx,
                )
                (offsets[1] ?: offsets[-1]?.let { -it })?.let { stepPx[0] = it }
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeables.forEachIndexed { i, placeable ->
                        val dy = offsets.getValue(labels[i].first)
                        val edgeX = centerXPx - sqrt((radiusPx * radiusPx - dy * dy).coerceAtLeast(0f))
                        placeable.place(
                            x = (edgeX + overlapPx - placeable.width).roundToInt().coerceAtLeast(0),
                            y = (centerYPx + dy - placeable.height / 2f).roundToInt(),
                        )
                    }
                }
            }
        }
    }
}

/** 끈 칸 수를 고를 수 있는 곡의 범위로 자른다. 지금 곡이 목록에 없으면 고르지 않는다. */
internal fun browseOffset(steps: Float, current: Int, lastIndex: Int): Int =
    if (current !in 0..lastIndex) 0 else steps.roundToInt().coerceIn(-current, lastIndex - current)

/**
 * 곡 이름 판마다 가운데 판으로부터의 세로 거리. 판 높이가 달라도 판 사이 틈이 [gaps] 그대로 남게 가장자리를
 * 기준으로 쌓는다. [heights] 의 열쇠는 가운데로부터의 칸 수다.
 */
internal fun trackLabelCenterOffsets(heights: Map<Int, Int>, gaps: List<Float>): Map<Int, Float> {
    val offsets = mutableMapOf(0 to 0f)
    for (side in listOf(1, -1)) {
        var edge = (heights[0] ?: 0) / 2f
        for (distance in 1..gaps.size) {
            val height = heights[side * distance] ?: break
            edge += gaps[distance - 1]
            offsets[side * distance] = side * (edge + height / 2f)
            edge += height
        }
    }
    return offsets
}

@Preview
@Composable
private fun ListeningModeDiscViewPreview() {
    JellyTubeTheme {
        ListeningModeDiscView(
            tracks = (1..6).map { ListeningModeTrackUiState(it, "비 오는 날의 노래 $it", "아티스트 $it", null) },
            currentIndex = 2,
            isPlaying = true,
            isInteractive = true,
            glassRegistry = rememberGlassPlateRegistry(),
            onSelectTrack = {},
            onTap = {},
            onInteract = {},
        )
    }
}
