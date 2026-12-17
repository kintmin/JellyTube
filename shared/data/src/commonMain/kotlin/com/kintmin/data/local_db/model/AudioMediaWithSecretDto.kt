package com.kintmin.data.local_db.model

import androidx.room.Embedded

data class AudioMediaWithSecretDto(
    @Embedded val audioMedia: AudioMediaEntity,
    val isSecret: Boolean,
)
