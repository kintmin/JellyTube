package com.kintmin.presentation.ui.listening_mode

import com.kintmin.presentation.designsystem.theme.color.JellyTubePalette

/** 감상모드 조작부의 유리 판. 뒤를 흐리는 것은 이펙트 렌더러이고, 이 둘은 그 위에 얹는 옅은 막과 테두리다. */
internal val glassPlateFill = JellyTubePalette.white.copy(alpha = 0.10f)
internal val glassPlateBorder = JellyTubePalette.white.copy(alpha = 0.22f)

/** 감상모드 음반의 판. 그림이 아니라 레코드판 색이다. */
internal val vinylDisc = JellyTubePalette.dark80
/** 판의 홈, 돌지 않는 빛 반사, 테두리. 검은 판 위에 얹는 옅은 흰빛이다. */
internal val vinylGroove = JellyTubePalette.white.copy(alpha = 0.06f)
internal val vinylGrooveFaint = JellyTubePalette.white.copy(alpha = 0.03f)
internal val vinylSheen = JellyTubePalette.white.copy(alpha = 0.16f)
internal val vinylRim = JellyTubePalette.white.copy(alpha = 0.22f)

/** 지금 줄에서 한 칸, 두 칸 이상 떨어진 줄. */
internal const val NEAR_LINE_ALPHA = 0.6f
internal const val FAR_LINE_ALPHA = 0.35f
internal const val NEAR_TRACK_LABEL_ALPHA = 0.65f
internal const val FAR_TRACK_LABEL_ALPHA = 0.4f
