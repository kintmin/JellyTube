package com.kintmin.domain.device_transfer.model

enum class MigrationFailureReason {
    /** 이 기기에서 재생할 수 없는 형식인데 원본 주소가 유튜브가 아니라 다시 받을 수 없다. */
    UNSUPPORTED_FORMAT,

    /** 재생할 수 없는 형식이라 원본에서 다시 받으려 했으나 실패했다. */
    REDOWNLOAD_FAILED,

    /** 보내는 기기가 목록에 음원 파일을 올리지 않았다. 그 기기에 파일이 없어 다시 해도 같다. */
    MISSING_ON_SENDER,

    /**
     * 목록에는 있던 파일을 받지 못했다(보내는 기기가 거부했거나 받은 크기가 다르다). 목록을 만든 뒤
     * 그 파일이 바뀐 것이라, 다시 하면 새 목록으로 받거나 [MISSING_ON_SENDER] 로 갈린다.
     */
    TRANSFER_FAILED,

    /** 백업에는 음원 파일이 없는데 원본 주소가 유튜브가 아니라 다시 받을 수 없다. */
    NOT_RESTORABLE,

    /** 기기 파일을 가리키던 곡인데 이 기기에서 같은 파일을 찾지 못했고, 원본 주소도 유튜브가 아니다. */
    DEVICE_AUDIO_NOT_FOUND,
}
