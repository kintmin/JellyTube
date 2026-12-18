package com.kintmin.domain.device_transfer.model

/** 곡의 음원은 앱 파일이거나 기기 파일 중 하나다. */
sealed interface MigrationAudioFile {

    data class App(val name: String) : MigrationAudioFile

    /** 원본을 앱이 갖지 않고 기기 파일을 가리킨다. [uri] 는 쓴 기기의 것이라 [sha256] 이 맞을 때만 같은 파일이다. */
    data class Device(val uri: String, val sha256: String) : MigrationAudioFile
}
