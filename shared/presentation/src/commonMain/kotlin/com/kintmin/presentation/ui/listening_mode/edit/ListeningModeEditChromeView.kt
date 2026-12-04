package com.kintmin.presentation.ui.listening_mode.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.unit.sp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.glassPlateBorder
import com.kintmin.presentation.theme.overlayContent
import com.kintmin.presentation.theme.overlayContentSecondary
import com.kintmin.presentation.ui.listening_mode.ListeningModePin
import com.kintmin.presentation.ui.listening_mode.chrome.GlassButton
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlate
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlateRegistry
import com.kintmin.presentation.ui.listening_mode.glass.rememberGlassPlateRegistry
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val EDIT_HINT_MILLIS = 4_000L
private val PINS_TOP_PADDING = 12.dp

/** 바꾼 것은 손을 뗄 때 이미 저장된다 — 저장 버튼 없이 "완료" 만 두는 이유다. */
@Composable
fun ListeningModeEditChromeView(
    glassRegistry: GlassPlateRegistry,
    pinsLyrics: Boolean,
    pinsPlaybackBar: Boolean,
    pinsDisc: Boolean,
    pinsClock: Boolean,
    onTogglePin: (ListeningModePin) -> Unit,
    onClickDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 편집하는 동안만 쓰는 도구라 옮긴 자리는 저장하지 않는다.
    var pinsOffset by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var pinsSize by remember { mutableStateOf(IntSize.Zero) }
    val topPaddingPx = with(LocalDensity.current) { PINS_TOP_PADDING.toPx() }

    Box(modifier = modifier.fillMaxSize().onSizeChanged { rootSize = it }) {
        GlassPlate(
            registry = glassRegistry,
            key = "edit-pins",
            cornerRadius = 26.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = PINS_TOP_PADDING)
                .offset { IntOffset(pinsOffset.x.roundToInt(), pinsOffset.y.roundToInt()) }
                .onSizeChanged { pinsSize = it }
                .pointerInput(Unit) {
                    detectDragGestures { change, amount ->
                        change.consume()
                        // 가운데 위가 처음 자리다. 그 자리에서 화면 네 가장자리까지만 옮긴다.
                        val startLeft = (rootSize.width - pinsSize.width) / 2f
                        val next = pinsOffset + amount
                        pinsOffset = Offset(
                            next.x.coerceIn(-startLeft, rootSize.width - pinsSize.width - startLeft),
                            next.y.coerceIn(-topPaddingPx, rootSize.height - pinsSize.height - topPaddingPx),
                        )
                    }
                },
        ) {
            Row(
                modifier = Modifier.padding(start = 8.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = "항상 보이기 옮기기",
                    tint = overlayContentSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Text(text = "항상 보이기", color = overlayContentSecondary, fontSize = 12.sp)
                PinToggle(label = "가사", checked = pinsLyrics) { onTogglePin(ListeningModePin.LYRICS) }
                PinToggle(label = "재생바", checked = pinsPlaybackBar) { onTogglePin(ListeningModePin.PLAYBACK_BAR) }
                PinToggle(label = "음반", checked = pinsDisc) { onTogglePin(ListeningModePin.DISC) }
                PinToggle(label = "시계", checked = pinsClock) { onTogglePin(ListeningModePin.CLOCK) }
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
                color = overlayContent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        // 조작부는 어디로든 옮겨지므로 안내를 고정해 두면 반드시 무언가를 가린다. 들어올 때만 잠깐 보인다.
        var showsHint by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) {
            delay(EDIT_HINT_MILLIS)
            showsHint = false
        }
        if (showsHint) {
            GlassPlate(
                registry = glassRegistry,
                key = "edit-hint",
                cornerRadius = 16.dp,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 78.dp),
            ) {
                Text(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    text = "빈 곳을 끌면 표지가 움직이고, 두 손가락으로 벌리면 확대됩니다",
                    color = overlayContent,
                    fontSize = 12.sp,
                )
        }
        }
    }
}

@Composable
private fun PinToggle(label: String, checked: Boolean, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .height(36.dp)
            .clip(shape)
            .then(
                if (checked) Modifier.background(overlayContent, shape) else Modifier.border(1.dp, glassPlateBorder, shape),
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val content = if (checked) MaterialTheme.colorScheme.background else overlayContent
        if (checked) {
            Icon(imageVector = Icons.Rounded.Check, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(text = label, color = content, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Preview
@Composable
private fun ListeningModeEditChromeViewPreview() {
    JellyTubeTheme {
        ListeningModeEditChromeView(
            glassRegistry = rememberGlassPlateRegistry(),
            pinsLyrics = true,
            pinsPlaybackBar = false,
            pinsDisc = true,
            pinsClock = false,
            onTogglePin = {},
            onClickDone = {},
        )
    }
}
