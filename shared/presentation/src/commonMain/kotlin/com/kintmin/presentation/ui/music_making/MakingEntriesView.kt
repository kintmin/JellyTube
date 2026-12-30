package com.kintmin.presentation.ui.music_making

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.card.CardRow
import com.kintmin.presentation.component.core.card.CardRowDivider
import com.kintmin.presentation.component.core.card.CardRowGroup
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
        CardRowGroup {
            CardRow(
                icon = Icons.Rounded.Interests,
                title = "화음 만들기",
                description = "화음부터 붙이면서 곡을 만듭니다",
                onClick = onClickChord,
            )
            CardRowDivider()
            CardRow(
                icon = Icons.Rounded.Piano,
                title = "프로젝트 만들기",
                description = "음표를 직접 찍어서 곡을 만듭니다",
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
