package com.kintmin.presentation.platform.share

import androidx.compose.runtime.Composable
import com.kintmin.presentation.platform.image.EncodedThumbnailImage

/** 그림 한 장을 OS 공유 시트로 넘긴다. 시트를 띄우지 못하면 false. */
fun interface ImageSharer {

    suspend fun share(image: EncodedThumbnailImage, title: String): Boolean
}

@Composable
expect fun rememberImageSharer(): ImageSharer
