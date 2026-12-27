package com.kintmin.presentation.ui.music_making

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.card.EntryCard
import com.kintmin.presentation.component.core.card.NavigateCard

/** 만들기를 시작하는 세 길. */
@Composable
internal fun MakingEntriesView(
    onClickTheme: () -> Unit,
    onClickChord: () -> Unit,
    onClickMelody: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NavigateCard(
            icon = Icons.Rounded.Palette,
            title = "테마로 곡 만들기",
            description = "분위기를 고르고 들으면서 바꿔 갑니다",
            onClick = onClickTheme,
        )
        // 설명이 접히는 줄 수가 달라도 두 카드의 높이를 맞춘다.
        Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EntryCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                icon = Icons.Rounded.Interests,
                title = "화음 만들기",
                description = "화음을 하나씩 골라 이어 갑니다",
                onClick = onClickChord,
            )
            EntryCard(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                icon = Icons.Rounded.Piano,
                title = "멜로디 만들기",
                description = "음표를 직접 찍고 음원을 겹칩니다",
                onClick = onClickMelody,
            )
        }
    }
}

@Preview
@Composable
private fun MakingEntriesViewPreview() {
    JellyTubeTheme {
        MakingEntriesView(onClickTheme = {}, onClickChord = {}, onClickMelody = {})
    }
}
