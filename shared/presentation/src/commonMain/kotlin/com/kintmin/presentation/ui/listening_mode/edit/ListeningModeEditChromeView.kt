package com.kintmin.presentation.ui.listening_mode.edit

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kintmin.domain.listening_mode.model.ListeningModeEffects
import com.kintmin.domain.listening_mode.model.ListeningModeLayout
import com.kintmin.domain.listening_mode.model.ListeningModePin
import com.kintmin.domain.listening_mode.model.ListeningModePlaybackBarStyle
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.listening_mode.chrome.GlassButton
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlate
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlateRegistry
import com.kintmin.presentation.ui.listening_mode.glass.rememberGlassPlateRegistry
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

private val EDIT_HINT_DURATION = 4.seconds
private val OPTIONS_TOP_PADDING = 12.dp

private enum class OptionGroup { SHOWN, EFFECTS }

/** 바꾼 것은 손을 뗄 때 이미 저장된다 — 저장 버튼 없이 "완료" 만 두는 이유다. */
@Composable
fun ListeningModeEditChromeView(
    glassRegistry: GlassPlateRegistry,
    layout: ListeningModeLayout,
    onTogglePin: (ListeningModePin) -> Unit,
    onSelectPlaybackBarStyle: (ListeningModePlaybackBarStyle) -> Unit,
    onSelectEffects: (ListeningModeEffects) -> Unit,
    onClickAddText: () -> Unit,
    onClickDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 편집하는 동안만 쓰는 도구라 옮긴 자리와 고른 묶음은 저장하지 않는다.
    var group by remember { mutableStateOf(OptionGroup.SHOWN) }
    var optionsOffset by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var optionsSize by remember { mutableStateOf(IntSize.Zero) }
    val topPaddingPx = with(LocalDensity.current) { OPTIONS_TOP_PADDING.toPx() }

    Box(modifier = modifier.fillMaxSize().onSizeChanged { rootSize = it }) {
        GlassPlate(
            registry = glassRegistry,
            key = "edit-options",
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = OPTIONS_TOP_PADDING)
                .offset { IntOffset(optionsOffset.x.roundToInt(), optionsOffset.y.roundToInt()) }
                .onSizeChanged { optionsSize = it }
                .pointerInput(Unit) {
                    detectDragGestures { change, amount ->
                        change.consume()
                        // 가운데 위가 처음 자리다. 그 자리에서 화면 네 가장자리까지만 옮긴다.
                        val startLeft = (rootSize.width - optionsSize.width) / 2f
                        val next = optionsOffset + amount
                        optionsOffset = Offset(
                            next.x.coerceIn(-startLeft, rootSize.width - optionsSize.width - startLeft),
                            next.y.coerceIn(-topPaddingPx, rootSize.height - optionsSize.height - topPaddingPx),
                        )
                    }
                },
        ) {
            Column(
                modifier = Modifier.padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "편집 도구 옮기기",
                        tint = JellyTubeTheme.colors.overlayContentSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    ListeningModeOptionChip(label = "표시", selected = group == OptionGroup.SHOWN, role = Role.Tab) {
                        group = OptionGroup.SHOWN
                    }
                    ListeningModeOptionChip(label = "이펙트", selected = group == OptionGroup.EFFECTS, role = Role.Tab) {
                        group = OptionGroup.EFFECTS
                    }
                }
                when (group) {
                    OptionGroup.SHOWN -> ListeningModeShownOptionsView(
                        layout = layout,
                        onTogglePin = onTogglePin,
                        onSelectPlaybackBarStyle = onSelectPlaybackBarStyle,
                        onClickAddText = onClickAddText,
                    )
                    OptionGroup.EFFECTS -> ListeningModeEffectOptionsView(effects = layout.effects, onSelectEffects = onSelectEffects)
                }
            }
        }
        GlassButton(
            registry = glassRegistry,
            key = "edit-done",
            onClick = onClickDone,
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
        ) {
            Text(
                modifier = Modifier.padding(horizontal = 20.dp),
                text = "완료",
                color = JellyTubeTheme.colors.overlayContent,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        // 조작부는 어디로든 옮겨지므로 안내를 고정해 두면 반드시 무언가를 가린다. 들어올 때만 잠깐 보인다.
        var showsHint by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) {
            delay(EDIT_HINT_DURATION)
            showsHint = false
        }
        if (showsHint) {
            GlassPlate(
                registry = glassRegistry,
                key = "edit-hint",
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
            ) {
                Text(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    text = "빈 곳을 끌면 표지가 움직이고, 두 손가락으로 벌리면 확대됩니다",
                    color = JellyTubeTheme.colors.overlayContent,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Preview
@Composable
private fun ListeningModeEditChromeViewPreview() {
    JellyTubeTheme {
        ListeningModeEditChromeView(
            glassRegistry = rememberGlassPlateRegistry(),
            layout = ListeningModeLayout.DEFAULT,
            onTogglePin = {},
            onSelectPlaybackBarStyle = {},
            onSelectEffects = {},
            onClickAddText = {},
            onClickDone = {},
        )
    }
}
