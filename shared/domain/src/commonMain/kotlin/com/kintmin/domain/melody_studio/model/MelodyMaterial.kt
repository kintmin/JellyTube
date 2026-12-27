package com.kintmin.domain.melody_studio.model

/** 레이어에 얹은 음원이 놓인 곳. */
sealed interface MelodyMaterial {

    /** 앱에 담긴 곡. 비밀 곡이 될 수 있어 제목은 함께 저장하지 않는다. */
    data class AppAudio(val audioMediaId: Int) : MelodyMaterial

    /** 기기에 있는 원본의 content URI. */
    data class DeviceAudio(val uri: String, val title: String) : MelodyMaterial {
        /** 무엇을 다시 고를지 알 수 있게 제목만 남긴다. 남의 기기에서 온 주소는 이 기기의 다른 파일을 가리킬 수 있다. */
        fun disconnected() = copy(uri = "")
    }

    /** 프로젝트가 복사해 가진 파일. 곡 목록에는 나오지 않는다. */
    data class CopiedAudio(val fileNameWithExt: String, val title: String) : MelodyMaterial {
        fun disconnected() = DeviceAudio(uri = "", title = title)
    }
}
