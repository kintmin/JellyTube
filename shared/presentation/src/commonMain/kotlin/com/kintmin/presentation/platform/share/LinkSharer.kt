package com.kintmin.presentation.platform.share

import androidx.compose.runtime.Composable

/** OS 공유 시트로 주소를 넘긴다. 복사도 시트 안에서 고른다. 시트를 띄우지 못하면 false. */
fun interface LinkSharer {

    fun share(url: String): Boolean
}

@Composable
expect fun rememberLinkSharer(): LinkSharer
