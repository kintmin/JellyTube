package com.kintmin.domain.melody_studio.model

class EmptyMelody(
    override val message: String = "들리는 소리가 없어 저장할 수 없습니다.",
) : Exception()
