package com.kintmin.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo

@Composable
actual fun isLandscapeWindow(): Boolean =
    LocalWindowInfo.current.containerSize.let { it.width > it.height }
