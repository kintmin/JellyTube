package com.kintmin.presentation.component.core.top_app_bar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.presentation.component.core.ExperimentalTag
import com.kintmin.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.TopAppBarDetailTitleStyle

/** 뒤로가기로 들어온 화면의 상단바. [overline] 은 제목 위에 작게 얹는 이 화면의 이름이다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailTopAppBar(
    title: String,
    onClickBack: () -> Unit,
    modifier: Modifier = Modifier,
    overline: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = JellyTubeTopAppBarDefaults.colors(),
    expandedHeight: Dp = JellyTubeTopAppBarDefaults.height,
    isExperimental: Boolean = false,
) {
    TopAppBar(
        modifier = modifier,
        expandedHeight = expandedHeight,
        title = {
            Column {
                if (overline != null) {
                    Text(
                        text = overline,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DetailTopAppBarTitle(text = title, modifier = Modifier.weight(1f, fill = false))
                    if (isExperimental) ExperimentalTag()
                }
            }
        },
        navigationIcon = { BackNavigationIconButton(onClick = onClickBack) },
        actions = actions,
        colors = colors,
    )
}

/**
 * 여러 개를 고르는 화면의 상단바. 고른 것이 있으면 제목이 개수로, 뒤로가기가 선택 해제로 바뀌고
 * 기기 뒤로가기도 화면을 나가기 전에 선택부터 푼다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionTopAppBar(
    title: String,
    selectedCount: Int,
    onClickBack: () -> Unit,
    onClearSelection: () -> Unit,
    subtitle: String? = null,
    selectedUnit: String = "곡",
    actions: @Composable RowScope.() -> Unit = {},
) {
    val isSelecting = selectedCount > 0
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = isSelecting,
    ) {
        onClearSelection()
    }
    TopAppBar(
        expandedHeight = JellyTubeTopAppBarDefaults.height,
        title = {
            if (isSelecting) {
                DetailTopAppBarTitle(text = "$selectedCount$selectedUnit 선택됨")
            } else {
                Column {
                    DetailTopAppBarTitle(text = title)
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = JellyTubeTheme.colors.contentMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        navigationIcon = {
            if (isSelecting) {
                IconButton(onClick = onClearSelection) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        modifier = Modifier.size(JellyTubeTopAppBarDefaults.iconSize),
                        contentDescription = "선택 해제",
                    )
                }
            } else {
                BackNavigationIconButton(onClick = onClickBack)
            }
        },
        actions = actions,
        colors = JellyTubeTopAppBarDefaults.colors(),
    )
}

@Composable
private fun DetailTopAppBarTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = text,
        style = TopAppBarDetailTitleStyle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun BackNavigationIconButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Rounded.ArrowBackIosNew,
            modifier = Modifier.size(JellyTubeTopAppBarDefaults.iconSize),
            contentDescription = "뒤로가기",
        )
    }
}

@Preview
@Composable
private fun DetailTopAppBarPreview() {
    JellyTubeTheme {
        DetailTopAppBar(
            title = "설정",
            onClickBack = {},
            actions = {
                IconButton(onClick = {}) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        modifier = Modifier.size(JellyTubeTopAppBarDefaults.iconSize),
                        contentDescription = "더보기",
                    )
                }
            },
        )
    }
}

@Preview
@Composable
private fun DetailTopAppBarOverlinePreview() {
    JellyTubeTheme {
        DetailTopAppBar(title = "밤편지", overline = "음원 편집", onClickBack = {})
    }
}

@Preview
@Composable
private fun SelectionTopAppBarPreview() {
    JellyTubeTheme {
        Column {
            SelectionTopAppBar(
                title = "곡 추가",
                subtitle = "운동할 때 듣는 음악",
                selectedCount = 0,
                onClickBack = {},
                onClearSelection = {},
            )
            SelectionTopAppBar(
                title = "곡 추가",
                selectedCount = 3,
                onClickBack = {},
                onClearSelection = {},
            )
        }
    }
}

@Preview
@Composable
private fun DetailTopAppBarTitlePreview() {
    JellyTubeTheme {
        DetailTopAppBarTitle(text = "설정")
    }
}

@Preview
@Composable
private fun BackNavigationIconButtonPreview() {
    JellyTubeTheme {
        BackNavigationIconButton(onClick = {})
    }
}
