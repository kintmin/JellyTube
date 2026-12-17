package com.kintmin.presentation.platform.screen

import androidx.compose.runtime.Composable

/**
 * [isDrawn] 이 참이 되는 순간을 **화면이 다 찼다고** OS 에 알린다. 첫 신고만 유효하다.
 *
 * 성능 측정이 "앱을 띄워 내용까지 보이기" 를 재는 유일한 길이다. 그것이 없으면 첫 프레임까지만
 * 재게 되는데, 목록은 그 뒤에 오므로 곡이 아무리 많아도 수치가 움직이지 않는다.
 */
@Composable
expect fun ReportFullyDrawnEffect(isDrawn: Boolean)
