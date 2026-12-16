package com.kintmin.presentation.designsystem.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val ExtraLargeCorner = 28.dp

val Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(ExtraLargeCorner),
)

/** 요약 카드. M3 의 largeIncreased(20dp) 자리인데 material3 1.4.0 에서 internal 이라 여기 둔다. */
val CardShape = RoundedCornerShape(20.dp)

val PillShape = RoundedCornerShape(percent = 50)

/** [inset] 만큼 안쪽에 놓여 extraLarge 와 같은 중심으로 둥근 모양. */
fun extraLargeInset(inset: Dp): CornerBasedShape = RoundedCornerShape(ExtraLargeCorner - inset)

fun CornerBasedShape.topOnly(): CornerBasedShape = copy(bottomStart = CornerSize(0), bottomEnd = CornerSize(0))
