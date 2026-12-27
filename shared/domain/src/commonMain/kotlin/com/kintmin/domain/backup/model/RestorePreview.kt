package com.kintmin.domain.backup.model

data class RestorePreview(
    val createdAtMillis: Long,
    val totalCount: Int,
    val alreadyOnDeviceCount: Int,
    val redownloadCount: Int,
    /** 기기 파일을 가리키던 곡. 이 기기에 같은 파일이 있으면 잇고, 없으면 원본 주소가 유튜브일 때만 다시 받는다. */
    val deviceAudioCount: Int,
    /** [deviceAudioCount] 중 잇지 못하면 다시 받는 곡. */
    val deviceAudioRedownloadableCount: Int,
    /** 원본이 유튜브 주소가 아니라 다시 받을 수 없는 곡. */
    val notRestorableCount: Int,
    /** 기기 곡을 하나도 잇지 못했을 때까지 넣은 최대치. */
    val estimatedDownloadBytes: Long,
    /** 뮤직랩에서 답한 문제. 곡과 달리 이미 이 기기에 있는 것도 센다. */
    val answeredQuestionCount: Int,
    /** 새로 들어오는 멜로디 프로젝트. */
    val melodyProjectCount: Int = 0,
    /** 들어오거나 끊긴 자리를 이을 프로젝트에 기기 원본이 얹혀 있다. 이으려면 음원 읽기 권한이 있어야 한다. */
    val hasMelodyDeviceAudio: Boolean = false,
)
