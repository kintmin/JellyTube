package com.kintmin.presentation.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

// M3 기본 스타일을 바탕으로 해야 플랫폼 글꼴 여백과 줄 높이 정렬 설정이 따라온다.
private val M3 = Typography()

val Typography = Typography(
    // 앱 전체 기본 글자다. M3 바탕 설정이 빠진 지금 모양을 바꾸면 모든 화면의 줄 간격이 달라진다.
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = M3.bodyMedium.copy(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
    bodySmall = M3.bodySmall.copy(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    headlineMedium = M3.headlineMedium.copy(fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = 0.sp),
    headlineSmall = M3.headlineSmall.copy(fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = 0.sp),
    titleLarge = M3.titleLarge.copy(fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = 0.sp),
    titleMedium = M3.titleMedium.copy(fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.15.sp),
    titleSmall = M3.titleSmall.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelLarge = M3.labelLarge.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = M3.labelMedium.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp),
    labelSmall = M3.labelSmall.copy(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp),
)

// 아래는 M3 스케일 밖의 크기다. 쓰임이 분명한 것만 둔다.

val TopAppBarRootTitleStyle = M3.titleLarge.copy(fontSize = 18.sp, lineHeight = 22.sp)
val TopAppBarDetailTitleStyle = M3.titleLarge.copy(fontSize = 16.sp, lineHeight = 20.sp)

val ChartLabelStyle = M3.labelSmall.copy(fontWeight = FontWeight.Normal, fontSize = 10.sp, letterSpacing = 0.sp)

/** 지금 부르는 가사 줄. 앞뒤 줄의 `bodyLarge` 보다 커야 한다. */
val LyricsActiveLineStyle = M3.bodyLarge.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 26.sp)

/** 다른 기기에 옮겨 적는 연결 코드. 자간은 한 글자씩 떨어져 읽히게 하려는 것이다. */
val PairingCodeStyle = M3.displaySmall.copy(fontWeight = FontWeight.Bold, fontSize = 40.sp, letterSpacing = 8.sp)

/** 글자 크기는 autoSize 가 아래 범위 안에서 정하므로 스타일에 두지 않는다. */
val FillWidthTextStyle = TextStyle(fontWeight = FontWeight.Light, textAlign = TextAlign.Center)
val FillWidthTextMinFontSize = 12.sp
val FillWidthTextMaxFontSize = 200.sp
