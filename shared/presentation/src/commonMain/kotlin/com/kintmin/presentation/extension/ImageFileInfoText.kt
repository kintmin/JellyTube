package com.kintmin.presentation.extension

import com.kintmin.domain.audio_media.model.ImageFileFormat
import com.kintmin.domain.audio_media.model.ImageFileInfo

val ImageFileInfo.aspectRatio: Float get() = widthPx.toFloat() / heightPx

/** "1280×720" */
val ImageFileInfo.resolutionText: String get() = "$widthPx×$heightPx"

val ImageFileFormat.displayName: String
    get() = when (this) {
        ImageFileFormat.JPEG -> "JPEG"
        ImageFileFormat.PNG -> "PNG"
        ImageFileFormat.WEBP -> "WebP"
        ImageFileFormat.GIF -> "GIF"
    }
