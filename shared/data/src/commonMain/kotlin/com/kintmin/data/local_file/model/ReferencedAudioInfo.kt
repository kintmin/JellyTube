package com.kintmin.data.local_file.model

data class ReferencedAudioInfo(
    val contentUri: String,
    val fileName: String,
    val sha256Hex: String,
    val title: String?,
    val artist: String?,
    val durationMs: Long?,
    val imageFileNameWithExt: String? = null,
)
