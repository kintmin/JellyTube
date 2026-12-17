package com.kintmin.presentation.ui.main.playlist.list_item

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.domain.playlist.model.PlaylistViewMode
import com.kintmin.presentation.designsystem.component.AccentTextButton
import com.kintmin.presentation.designsystem.component.list.SectionHeader
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.main.playlist.PlaylistIntent

@Composable
fun PlaylistUserHeaderView(
    viewMode: PlaylistViewMode,
    userItemCount: Int,
    sendIntent: (PlaylistIntent) -> Unit,
    onClickAdd: () -> Unit,
    showDivider: Boolean = true,
) {
    SectionHeader(
        text = "내 플레이리스트",
        showDivider = showDivider,
        action = {
            // 빈 상태가 제 CTA 를 갖는다. 같은 명령으로 가는 버튼을 둘 보이지 않게 한다.
            if (userItemCount == 0) return@SectionHeader
            PlaylistViewModeActionView(
                selected = viewMode,
                onSelect = { sendIntent(PlaylistIntent.OnSelectViewMode(it)) },
            )
            // 바꿀 것이 없으면 빈 시트가 올라온다. 누를 수 없게 막는다.
            PlaylistReorderActionView(
                enabled = userItemCount > 1,
                onClick = { sendIntent(PlaylistIntent.OnClickShowReorderBottomSheet) },
            )
            AccentTextButton(text = "새로 만들기", onClick = onClickAdd, icon = Icons.Rounded.Add)
        },
    )
}

@Preview
@Composable
fun PlaylistUserHeaderPreview() {
    JellyTubeTheme {
        PlaylistUserHeaderView(
            viewMode = PlaylistViewMode.GRID,
            userItemCount = 3,
            sendIntent = {},
            onClickAdd = {},
        )
    }
}
