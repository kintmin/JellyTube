package com.kintmin.presentation.ui.listening_mode.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.listening_mode.model.ListeningModeCamera
import com.kintmin.domain.listening_mode.model.ListeningModeEffects
import com.kintmin.domain.listening_mode.model.ListeningModeScreenEffect
import com.kintmin.domain.listening_mode.model.ListeningModeWeather
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

private val WEATHER_LABELS = listOf(
    ListeningModeWeather.NONE to "없음",
    ListeningModeWeather.RAIN to "비",
    ListeningModeWeather.SNOW to "눈",
    ListeningModeWeather.DUST to "먼지",
)
private val SCREEN_LABELS = listOf(
    ListeningModeScreenEffect.NONE to "없음",
    ListeningModeScreenEffect.DROPS to "물방울",
    ListeningModeScreenEffect.GLITCH to "글리치",
    ListeningModeScreenEffect.FILM to "필름",
)
private val CAMERA_LABELS = listOf(
    ListeningModeCamera.NONE to "없음",
    ListeningModeCamera.SWAY to "흔들림",
)

@Composable
fun ListeningModeEffectOptionsView(effects: ListeningModeEffects, onSelectEffects: (ListeningModeEffects) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OptionRow("날씨", WEATHER_LABELS, effects.weather) { onSelectEffects(effects.copy(weather = it)) }
        OptionRow("화면", SCREEN_LABELS, effects.screen) { onSelectEffects(effects.copy(screen = it)) }
        OptionRow("카메라", CAMERA_LABELS, effects.camera) { onSelectEffects(effects.copy(camera = it)) }
    }
}

@Composable
private fun <T> OptionRow(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        OptionLabel(text = label)
        options.forEach { (value, text) ->
            ListeningModeOptionChip(label = text, selected = value == selected, role = Role.RadioButton) { onSelect(value) }
        }
    }
}

@Preview
@Composable
private fun ListeningModeEffectOptionsViewPreview() {
    JellyTubeTheme {
        ListeningModeEffectOptionsView(
            effects = ListeningModeEffects(ListeningModeWeather.RAIN, ListeningModeScreenEffect.NONE, ListeningModeCamera.NONE),
            onSelectEffects = {},
        )
    }
}
