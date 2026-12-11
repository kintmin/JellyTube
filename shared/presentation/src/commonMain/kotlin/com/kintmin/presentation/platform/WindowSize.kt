package com.kintmin.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntSize

/** 앱 창의 크기(px). */
@Composable
expect fun windowSize(): IntSize
