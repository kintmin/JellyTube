package com.kintmin.domain.audio_media.model

/** 곡의 원본이 놓인 곳. [location] 은 플레이어·디코더에 그대로 넘기는 값이다. */
sealed interface AudioFile {
    val location: String

    /** [other] 로 바뀌면 소리도 달라지는지. 앱과 기기 사이를 옮긴 것은 같은 소리다. */
    fun isReplacedBy(other: AudioFile): Boolean = this is App && other is App && this != other

    /** 앱 폴더의 파일. 곡을 지우면 함께 지운다. */
    data class App(val fullPath: String) : AudioFile {
        override val location: String get() = fullPath
    }

    /** 기기에 있는 원본의 content URI. 앱은 읽기만 하고 지우지 않는다. */
    data class Device(val uri: String) : AudioFile {
        override val location: String get() = uri
    }
}
