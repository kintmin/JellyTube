package com.kintmin.presentation.ui.setting.section

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.theme.contentSubtle
import com.kintmin.presentation.theme.destructiveContent

/**
 * 설정 화면의 한 항목. [onClick]이 null이면 정보 표시용으로 클릭되지 않는다.
 * [description]은 제목 아래 보조 문구(현재 값 또는 설명)로 표시하고,
 * [trailing]에는 Switch·진행 표시·이동 화살표 등을 넣는다.
 * [isDescriptionWarning]은 들어가 보지 않아도 알아야 하는 상태에만 쓴다.
 * [enabled]가 false면 아이콘과 문구를 흐리게 그린다. [trailing]은 진행 표시가 들어올 수 있어 흐리지 않는다.
 */
@Composable
fun SettingItemView(
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null,
    isDescriptionWarning: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .then(
                if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier
            )
            .padding(horizontal = ITEM_HORIZONTAL_PADDING, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ICON_TEXT_GAP),
    ) {
        val contentAlpha = if (enabled) 1f else DISABLED_CONTENT_ALPHA
        if (icon != null) {
            Icon(
                modifier = Modifier.size(ICON_SIZE).alpha(contentAlpha),
                imageVector = icon,
                contentDescription = null,
                tint = contentSubtle,
            )
        }
        Column(
            modifier = Modifier.weight(1f).alpha(contentAlpha),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDescriptionWarning) destructiveContent else contentMuted,
                )
            }
        }
        trailing?.invoke()
    }
}

private val ITEM_HORIZONTAL_PADDING = 16.dp
private val ICON_SIZE = 22.dp
private val ICON_TEXT_GAP = 16.dp

/** 아이콘이 있는 항목의 제목이 시작하는 자리. 항목 사이에 놓는 설명 문구를 여기에 맞춘다. */
val SettingItemTextStart: Dp = ITEM_HORIZONTAL_PADDING + ICON_SIZE + ICON_TEXT_GAP

// Material 3 의 비활성 콘텐츠 불투명도.
private const val DISABLED_CONTENT_ALPHA = 0.38f

/** 다른 화면으로 이동하는 항목의 trailing 화살표. */
@Composable
fun SettingNavigateIcon(contentDescription: String?) {
    Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = contentDescription,
        tint = contentMuted,
    )
}

@Preview
@Composable
fun SettingItemViewPreview() {
    JellyTubeTheme {
        SettingItemView(
            title = "버전",
            icon = Icons.Rounded.Info,
            description = "1.2.2",
            onClick = null,
        )
    }
}

@Preview
@Composable
fun SettingItemViewWarningPreview() {
    JellyTubeTheme {
        SettingItemView(
            title = "백업 및 복원",
            icon = Icons.Rounded.Info,
            description = "백업 폴더를 지정하세요",
            isDescriptionWarning = true,
            onClick = {},
            trailing = { SettingNavigateIcon(contentDescription = null) },
        )
    }
}

@Preview
@Composable
fun SettingNavigateItemViewPreview() {
    JellyTubeTheme {
        SettingItemView(
            title = "PC에서 공유받기",
            icon = Icons.Rounded.Computer,
            onClick = {},
            trailing = { SettingNavigateIcon(contentDescription = null) },
        )
    }
}
