package com.kintmin.presentation.platform.share

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private fun Context.shareLink(url: String): Boolean {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, url)
    }
    return runCatching { startActivity(Intent.createChooser(sendIntent, null)) }.isSuccess
}

@Composable
actual fun rememberLinkSharer(): LinkSharer {
    val context = LocalContext.current
    return remember(context) { LinkSharer { context.shareLink(it) } }
}
