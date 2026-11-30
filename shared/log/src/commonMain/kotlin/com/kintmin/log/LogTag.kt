package com.kintmin.log

/**
 * 기능 단위의 로그 태그. 한 기능을 공유 코드와 양 플랫폼이 나눠 찍으므로, 태그가 그것들을
 * 묶는 유일한 결합 키다 — 호출부가 문자열로 고르면 어긋나도 아무도 모른다.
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
