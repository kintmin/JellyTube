package com.kintmin.presentation.ui.thumbnail_edit.palette

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme

/** 0~255 를 치는 칸. 슬라이더와 같은 값을 보여 주고, 치면 슬라이더가 따라간다. */
@Composable
internal fun ThumbnailChannelField(
    value: Int,
    onValueChange: (Int) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ThumbnailColorTextField(
        text = value.toString(),
        filter = ::filterChannelText,
        // 255 를 넘게 쳐도 칸이 자른 값을 바로 보여 준다.
        normalize = { typed -> parseChannel(typed)?.toString() ?: typed },
        onCommit = { typed -> parseChannel(typed)?.let(onValueChange) },
        onFinished = onFinished,
        keyboardType = KeyboardType.Number,
        width = 64.dp,
        modifier = modifier,
    )
}

/** `#` 뒤의 여섯 자리를 치는 칸. 다 채워졌을 때만 색이 바뀐다. */
@Composable
internal fun ThumbnailHexField(
    argb: Int,
    onColorChange: (Int) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "#",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ThumbnailColorTextField(
            text = hexOf(argb),
            filter = ::filterHexText,
            normalize = { it },
            onCommit = { typed -> parseHex(typed)?.let(onColorChange) },
            onFinished = onFinished,
            // Ascii 는 삼성 키보드가 무시하고 한글 배열을 띄워 A~F 를 칠 수 없다. Password 는 라틴 배열을 강제한다.
            keyboardType = KeyboardType.Password,
            width = 96.dp,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

/**
 * 밖의 값과 치는 중의 글자를 따로 든다. **치는 중에 밖의 값으로 덮으면 지우고 다시 치는 중간이
 * 깨진다.** 밖에서 온 값이 지금 친 글자와 다를 때만 글자를 바꾸고, 포커스를 잃으면 확정되지 않은
 * 글자를 버리고 밖의 값으로 돌아간다.
 */
@Composable
private fun ThumbnailColorTextField(
    text: String,
    filter: (String) -> String,
    normalize: (String) -> String,
    onCommit: (String) -> Unit,
    onFinished: () -> Unit,
    keyboardType: KeyboardType,
    width: Dp,
    modifier: Modifier = Modifier,
) {
    var typed by remember { mutableStateOf(text) }
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(text) {
        // 친 글자가 이미 이 값을 뜻하면 그대로 둔다. 안 그러면 치는 도중에 글자가 덮인다.
        if (normalize(typed) != text) typed = text
    }

    BasicTextField(
        value = typed,
        onValueChange = { raw ->
            val next = normalize(filter(raw))
            typed = next
            onCommit(next)
        },
        modifier = modifier
            .width(width)
            .height(44.dp)
            .onFocusChanged { focus ->
                if (isFocused && !focus.isFocused) {
                    typed = text
                    onFinished()
                }
                isFocused = focus.isFocused
            },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = MaterialTheme.shapes.small,
                    ),
                contentAlignment = Alignment.Center,
            ) { inner() }
        },
    )
}

@Preview
@Composable
private fun ThumbnailColorTextFieldPreview() {
    JellyTubeTheme {
        Row {
            ThumbnailChannelField(value = 128, onValueChange = {}, onFinished = {})
            ThumbnailHexField(argb = 0xFFA1B2C3.toInt(), onColorChange = {}, onFinished = {})
        }
    }
}
