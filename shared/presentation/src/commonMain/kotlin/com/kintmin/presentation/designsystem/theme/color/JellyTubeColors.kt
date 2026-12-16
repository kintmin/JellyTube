package com.kintmin.presentation.designsystem.theme.color

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class JellyTubeColors(
    // ── 글자·아이콘 단계. 본문은 colorScheme.onSurface 다.
    val contentSubtle: Color,
    val contentMuted: Color,
    val contentDisabled: Color,
    /** 비활성이 아니라 존재감만 낮춘 글자·아이콘. 눈금이나 빈 상태의 그림이다. */
    val contentFaint: Color,

    val outlineSubtle: Color,
    val emptyTrack: Color,

    // ── 강조색 단계. 밝은 쪽부터.
    val accentLight: Color,
    val accentMid: Color,
    val accentContent: Color,
    val accentDeep: Color,

    /** 어두운 면 위의 파괴적 동작 글자. 채우는 버튼은 colorScheme.error 다. */
    val destructiveContent: Color,

    val selectedFill: Color,
    val subtleFill: Color,

    // ── 그림·scrim·파형처럼 테마 면이 아닌 어두운 바닥 위.
    val overlayContent: Color,
    val overlayContentSecondary: Color,
    val overlayContentMuted: Color,
    val overlayContentFaint: Color,

    val overlayScrimSoft: Color,
    val overlayScrim: Color,
    val overlayScrimStrong: Color,
)
