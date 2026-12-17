package com.kintmin.presentation.ui.listening_mode.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.listening_mode.model.ListeningModeLayout
import com.kintmin.domain.listening_mode.model.ListeningModePin
import com.kintmin.domain.listening_mode.model.ListeningModePlaybackBarStyle
import com.kintmin.domain.listening_mode.rule.ListeningModeTexts
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

private val SHOWN_PINS = listOf(
    ListeningModePin.LYRICS to "가사",
    ListeningModePin.PLAYBACK_BAR to "재생바",
    ListeningModePin.DISC to "음반",
    ListeningModePin.CLOCK to "시계",
)

@Composable
fun ListeningModeShownOptionsView(
    layout: ListeningModeLayout,
    onTogglePin: (ListeningModePin) -> Unit,
    onSelectPlaybackBarStyle: (ListeningModePlaybackBarStyle) -> Unit,
    onClickAddText: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            SHOWN_PINS.forEach { (pin, label) ->
                ListeningModeOptionChip(label = label, selected = layout.shows(pin), role = Role.Checkbox) { onTogglePin(pin) }
            }
            // 상한에 닿으면 감춘다. 누를 수 있는데 아무 일도 없으면 고장으로 보인다.
            if (layout.texts.size < ListeningModeTexts.MAX_COUNT) {
                ListeningModeOptionChip(
                    label = "글씨 넣기",
                    selected = false,
                    role = Role.Button,
                    leadingIcon = Icons.Rounded.Add,
                    onClick = onClickAddText,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OptionLabel(text = "재생바")
            ListeningModeOptionChip(
                label = "막대",
                selected = layout.playbackBarStyle == ListeningModePlaybackBarStyle.BAR,
                role = Role.RadioButton,
            ) { onSelectPlaybackBarStyle(ListeningModePlaybackBarStyle.BAR) }
            ListeningModeOptionChip(
                label = "시간",
                selected = layout.playbackBarStyle == ListeningModePlaybackBarStyle.TEXT,
                role = Role.RadioButton,
            ) { onSelectPlaybackBarStyle(ListeningModePlaybackBarStyle.TEXT) }
        }
    }
}

@Composable
internal fun OptionLabel(text: String) {
    Text(text = text, color = JellyTubeTheme.colors.overlayContentSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(48.dp))
}

@Preview
@Composable
private fun ListeningModeShownOptionsViewPreview() {
    JellyTubeTheme {
        ListeningModeShownOptionsView(
            layout = ListeningModeLayout.DEFAULT,
            onTogglePin = {},
            onSelectPlaybackBarStyle = {},
            onClickAddText = {},
        )
    }
}
