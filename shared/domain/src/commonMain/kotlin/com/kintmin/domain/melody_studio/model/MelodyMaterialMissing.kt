package com.kintmin.domain.melody_studio.model

class MelodyMaterialMissing(
    override val message: String = "끊긴 음원이 있어 저장할 수 없습니다. 다시 고르거나 레이어를 지워 주세요.",
) : Exception()
