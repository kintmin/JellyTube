package com.kintmin.presentation.component.artwork

import androidx.compose.ui.graphics.compositeOver
import com.kintmin.presentation.designsystem.theme.color.DarkJellyTubeColors
import com.kintmin.presentation.designsystem.theme.color.JellyTubePalette

val artworkBackdropFallback = listOf(JellyTubePalette.umber40, JellyTubePalette.umber10, JellyTubePalette.umber5)

/**
 * 앨범아트 대표색을 끌어올릴 때 대는 면. 썸네일 위 overlayScrimStrong 이 가장 밝아지는
 * 경우(흰 앨범아트)이고 emptyTrack 보다 불리해서, 이 하나로 재생바와 썸네일을 함께 만족시킨다.
 */
val accentContrastSurface = DarkJellyTubeColors.overlayScrimStrong.compositeOver(JellyTubePalette.white)

/**
 * 대표색을 아직 읽지 못했을 때의 강조색. **회색이어야 한다** — 어느 대표색으로 바뀌어도
 * 색 변화로 읽히지 않는다. 테마 강조색을 두면 첫 재생에서 파랑이 곡 색으로 튀는 것이 보인다.
 */
val artworkAccentFallback = JellyTubePalette.gray60
