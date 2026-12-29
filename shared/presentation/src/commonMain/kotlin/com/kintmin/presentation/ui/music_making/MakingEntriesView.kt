package com.kintmin.presentation.ui.music_making

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.component.core.card.NavigateCard
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.presentation.component.core.list.ActionRowNavigateIcon

/** 만들기를 시작하는 세 길. */
@Composable
internal fun MakingEntriesView(
    onClickTheme: () -> Unit,
    onClickChord: () -> Unit,
    onClickMelody: () -> Unit,
) {
    Column {
        Box(modifier = Modifier.padding(horizontal = screenHorizontalMargin)) {
            NavigateCard(
                icon = Icons.Rounded.Palette,
                title = "테마로 곡 만들기",
                description = "분위기를 고르고 들으면서 바꿔 갑니다",
                onClick = onClickTheme,
            )
        }
        ActionRow(
            modifier = Modifier.padding(top = 8.dp),
            icon = Icons.Rounded.Interests,
            title = "화음 만들기",
            description = "화음부터 붙이고 멜로디를 얹어 곡을 만듭니다",
            onClick = onClickChord,
            trailing = { ActionRowNavigateIcon(contentDescription = null) },
        )
        ActionRow(
            icon = Icons.Rounded.Piano,
            title = "프로젝트 만들기",
            description = "멜로디부터 음표를 직접 찍고 화음을 붙여 곡을 만듭니다",
            onClick = onClickMelody,
            trailing = { ActionRowNavigateIcon(contentDescription = null) },
        )
    }
}

@Preview
@Composable
private fun MakingEntriesViewPreview() {
    JellyTubeTheme {
        MakingEntriesView(onClickTheme = {}, onClickChord = {}, onClickMelody = {})
    }
}
