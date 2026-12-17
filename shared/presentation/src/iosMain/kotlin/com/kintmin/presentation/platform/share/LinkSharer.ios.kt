package com.kintmin.presentation.platform.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSURL

@Composable
actual fun rememberLinkSharer(): LinkSharer = remember {
    LinkSharer { url -> NSURL.URLWithString(url)?.let { presentShareSheet(listOf(it)) } ?: false }
}
