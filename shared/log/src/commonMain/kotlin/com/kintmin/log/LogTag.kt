package com.kintmin.log

/**
 * 기능 단위의 로그 태그. 누가 찍든(공유 코드·Android·iOS) 같은 기능의 태그는 여기 한 곳으로
 * 모인다 — 호출부가 문자열로 고르면 어긋나도 아무도 모른다.
 *
 * 기구 이름을 넣지 않는다. 어느 기구가 했는지는 메시지 본문에 쓴다.
 */
object LogTag {
    const val PLAYBACK = "Playback"
    const val DOWNLOAD = "Download"
    const val AUDIO_EDIT = "AudioEdit"
    const val MELODY_STUDIO = "MelodyStudio"
    const val AUDIO_MEDIA = "AudioMedia"
    const val LYRICS = "Lyrics"
    const val STEP_COUNT = "StepCount"
    const val DEVICE_TRANSFER = "DeviceTransfer"
    const val SERVICE_ADVERTISE = "ServiceAdvertise"
    const val LISTENING_MODE = "ListeningMode"
    const val EAR_TRAINING = "EarTraining"
}
