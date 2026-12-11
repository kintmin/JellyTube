package com.kintmin.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize

@Composable
actual fun windowSize(): IntSize = LocalWindowInfo.current.containerSize
