package com.kintmin.log

/**
 * 같은 일을 플랫폼마다 다른 기구가 하는 자리의 태그. 쌍이 어긋나면 수집기에서 두 플랫폼을
 * 한 쿼리로 묶을 수 없다 — 이유는 플랫폼마다 달라도 되지만 태그는 결합 키라서 같아야 한다.
 *
 * 기구 이름을 넣지 않는다. 어느 기구가 했는지는 메시지 본문에 쓴다.
 */
object LogTag {
    const val PLAYBACK = "Playback"
    const val DOWNLOAD = "Download"
    const val AUDIO_EDIT = "AudioEdit"
    const val AUDIO_MEDIA = "AudioMedia"
    const val LYRICS = "Lyrics"
    const val STEP_COUNT = "StepCount"
    const val DEVICE_TRANSFER = "DeviceTransfer"
    const val SERVICE_ADVERTISE = "ServiceAdvertise"
}
