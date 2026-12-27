package com.kintmin.domain.device_transfer.model

/** 새로 들일 프로젝트. 악보의 레이어가 가리키는 곡은 아직 보내는 쪽 id 라 [materialAudioMedias] 로 바꿔 넣는다. */
data class MigrationMelodyProjectAddition(
    val project: MigrationMelodyProject,
    /** 완성곡. 오지 않았으면 null 이고 프로젝트만 남는다. */
    val audioMedia: MigrationRef?,
    val materialAudioMedias: Map<Int, MigrationRef>,
)
