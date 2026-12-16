package com.kintmin.presentation.designsystem.component.text_field

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.animation.FloatingFieldVisibility
import com.kintmin.presentation.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/**
 * 상단 바의 [SearchToggleButton] 으로 여닫는 floating 검색 필드. 닫을 때는 [onClose] 가 검색어도 비운다.
 *
 * 상단 바 안에 두지 않는다 — innerPadding 이 늘어 목록이 통째로 밀린다.
 */
@Composable
fun CollapsibleSearchField(
    modifier: Modifier = Modifier,
    visible: Boolean,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }

    FloatingFieldVisibility(
        modifier = modifier,
        visible = visible,
    ) {
        // AnimatedVisibility 안에서 요청한다. 바깥에서 visible 로 걸면 필드가 아직 붙지 않은
        // 시점에 돌 수 있다.
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
        SearchField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .floatingField()
                .focusRequester(focusRequester),
            value = value,
            placeholder = placeholder,
            onValueChange = onValueChange,
            onCloseWhenEmpty = onClose,
        )
    }
}

/** 열림 여부와 상관없이 아이콘은 돋보기다. 필드에도 X 가 있어 둘이 같으면 무엇을 닫는지 읽히지 않는다. */
@Composable
fun SearchToggleButton(
    isSearchFieldVisible: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Rounded.Search,
            modifier = Modifier.size(JellyTubeTopAppBarDefaults.iconSize),
            contentDescription = if (isSearchFieldVisible) "검색 닫기" else contentDescription,
        )
    }
}

@Preview
@Composable
private fun SearchToggleButtonPreview() {
    JellyTubeTheme {
        SearchToggleButton(isSearchFieldVisible = false, contentDescription = "곡 검색", onClick = {})
    }
}

@Preview
@Composable
private fun CollapsibleSearchFieldPreview() {
    JellyTubeTheme {
        CollapsibleSearchField(
            visible = true,
            value = "밤편지",
            placeholder = "곡 이름 검색",
            onValueChange = {},
            onClose = {},
        )
    }
}
