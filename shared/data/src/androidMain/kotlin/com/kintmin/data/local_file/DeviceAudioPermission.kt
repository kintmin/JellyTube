package com.kintmin.data.local_file

import android.Manifest
import android.os.Build

/** 기기 원본을 MediaStore 로 계속 읽는 데 필요한 권한. 앱 모듈이 같은 값으로 요청한다. */
val DEVICE_AUDIO_PERMISSION: String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE
