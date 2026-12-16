package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.presentation.designsystem.theme.color.JellyTubePalette

/**
 * 지우개가 닿은 자리를 보여 주는 테두리.
 *
 * **테마를 따르지 않는다** — 뒤에 오는 것이 사용자가 올린 아무 사진이라, 테마 색으로 그리면
 * 어떤 사진에서는 통째로 사라진다. 밝은 선을 어두운 선으로 감싸 **어느 배경에서도 한쪽은
 * 보이게** 한다.
 */
internal val thumbnailCursorCore = JellyTubePalette.white

internal val thumbnailCursorEdge = JellyTubePalette.black

internal const val CROP_GUIDE_ALPHA = 0.3f
