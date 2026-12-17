package com.kintmin.presentation.designsystem.theme

import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButtonColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** 테두리·글자 버튼의 기본 글자색 primary 는 surface 위에서 대비가 2.6:1 이라 덮어 쓴다. */
object JellyTubeButtonColors {
    /** 취소·계속 편집처럼 주 동작 옆의 보조 동작. OutlinedButton 과 쓴다. */
    @Composable
    fun secondary(): ButtonColors =
        ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)

    /** 상단바 actions 같은 글자 버튼. TextButton 과 쓴다. */
    @Composable
    fun text(): ButtonColors =
        ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)

    /** 되돌릴 수 없는 동작 — 지우거나 편집을 버린다. Button 과 쓴다. */
    @Composable
    fun destructive(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError,
    )

    /** 되돌릴 수 있는 빼기·해제. OutlinedButton 과 쓴다. */
    @Composable
    fun removal(): ButtonColors = ButtonDefaults.outlinedButtonColors(contentColor = JellyTubeTheme.colors.destructiveContent)

    /** 글자 버튼으로 두는 지우기. TextButton 과 쓴다. */
    @Composable
    fun destructiveText(): ButtonColors = ButtonDefaults.textButtonColors(contentColor = JellyTubeTheme.colors.destructiveContent)

    /** secondaryContainer 배너 위의 글자 버튼. TextButton 과 쓴다. */
    @Composable
    fun textOnSecondaryContainer(): ButtonColors =
        ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
}

object JellyTubeIconButtonColors {
    /** 값을 한 단계씩 올리고 내리는 작은 버튼. */
    @Composable
    fun tonalStep(): IconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = JellyTubeTheme.colors.selectedFill,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )

    /** 켜고 끄는 도구. 켜졌을 때만 칠한다. */
    @Composable
    fun toggle(): IconToggleButtonColors = IconButtonDefaults.iconToggleButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface,
        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    )
}
