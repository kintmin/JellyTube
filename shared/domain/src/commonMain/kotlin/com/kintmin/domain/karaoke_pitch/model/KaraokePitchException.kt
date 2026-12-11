package com.kintmin.domain.karaoke_pitch.model

sealed class KaraokePitchException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /** 분석 엔진이 이 기기의 CPU 용으로 배포되지 않았다. */
    class UnsupportedDevice(abis: List<String>) : KaraokePitchException("지원하지 않는 ABI: $abis")

    /** 엔진이나 모델을 받지 못했다. 망이 끊겼거나 서버가 거절했다. */
    class DownloadFailed(fileName: String, cause: Throwable?) : KaraokePitchException("받기 실패: $fileName", cause)

    /** 음원 파일을 PCM 으로 풀지 못했다. 파일이 깨졌거나 기기가 그 형식을 풀지 못한다. */
    class DecodeFailed(cause: Throwable) : KaraokePitchException("디코드 실패", cause)

    /** 받은 파일이 앱에 고정한 해시와 다르다. */
    class IntegrityMismatch(fileName: String) : KaraokePitchException("해시 불일치: $fileName")

    /** 분석했지만 노래 목소리로 볼 음표가 하나도 없다. */
    class NoVoice : KaraokePitchException("음표가 없다")
}
