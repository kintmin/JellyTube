package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.rule.hasMelody
import com.kintmin.domain.chord_studio.rule.singTune
import com.kintmin.presentation.component.core.AccentTextButton
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.text.listeningText
import com.kintmin.presentation.ui.chord_studio.text.offBarMarkOf
import com.kintmin.presentation.ui.chord_studio.text.textOf
import com.kintmin.presentation.ui.chord_studio.tune.TuneThumbnail

internal fun LazyListScope.songThemeItems(
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    item(key = "themes") {
        SamplesHeader(title = "테마 고르기", description = descriptionIn(data.placement), showDivider = hasOptionsAbove)
    }
    items(items = SongTheme.entries, key = { it.name }) { theme ->
        val browsed = data.browsedSongs[theme]
        val song = remember(data.placement, data.theme, data.progression, browsed) { data.songOf(theme) }
        val sung = remember(song, data.placement) { singTune(song, data.placement) }
        val (name, term, reason) = theme.textOf(song)
        ChordSampleRow(
            name = name,
            term = term,
            detail = reason,
            isSounding = data.sounding?.sample == song,
            onClick = { sendIntent(ChordStudioIntent.OnClickSample(song)) },
            actionText = "고르기",
            onClickAction = { sendIntent(ChordStudioIntent.OnChooseTheme(theme)) },
            mark = data.placement?.offBarMarkOf(song.variation.pattern),
            // 이미 멜로디가 있는 자리에는 가락을 얹지 않아 그릴 것도, 바꿔 들을 것도 없다.
            footer = sung?.let {
                {
                    OtherSongRow(
                        sung = it,
                        onClickPrevious = { sendIntent(ChordStudioIntent.OnClickPreviousSong(theme)) }
                            .takeIf { browsed != null && browsed.index > 0 },
                        onClickOther = { sendIntent(ChordStudioIntent.OnClickOtherSong(theme)) },
                    )
                }
            },
        )
    }
}

/** 가락의 모양과, 그것을 같은 테마의 다른 곡으로 바꾸는 단추. [onClickPrevious] 가 null 이면 돌아갈 곡이 없다. */
@Composable
private fun OtherSongRow(sung: SungTune, onClickPrevious: (() -> Unit)?, onClickOther: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 돌아갈 곡이 생겨도 그림이 밀리지 않게 자리를 비워 둔다.
        Box(modifier = Modifier.size(48.dp)) {
            if (onClickPrevious != null) {
                IconButton(onClick = onClickPrevious) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "앞에 들은 곡")
                }
            }
        }
        TuneThumbnail(modifier = Modifier.weight(1f).padding(end = 4.dp), sung = sung)
        AccentTextButton(text = "다른 곡", icon = Icons.Rounded.Refresh, onClick = onClickOther)
    }
}

private fun descriptionIn(placement: ChordPlacement?): String = listOfNotNull(
    placement.listeningText,
    if (placement?.hasMelody == true) {
        "멜로디에 어울리는 화음을 멜로디가 끝날 때까지 깝니다."
    } else {
        "마음에 안 들면 다른 곡으로 바꿔 보세요."
    },
    "고른 뒤에도 하나씩 바꿀 수 있습니다.",
).joinToString(" ")

@Preview
@Composable
private fun OtherSongRowPreview() {
    val song = ChordStudioUiState().songOf(SongTheme.RAINY_WINDOW)
    JellyTubeTheme {
        OtherSongRow(sung = checkNotNull(singTune(song, placement = null)), onClickPrevious = {}, onClickOther = {})
    }
}
