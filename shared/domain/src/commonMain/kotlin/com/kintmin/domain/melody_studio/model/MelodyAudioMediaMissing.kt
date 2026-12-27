package com.kintmin.domain.melody_studio.model

class MelodyAudioMediaMissing(
    override val message: String = "바꿀 원래 곡이 없습니다. 새 곡으로 저장해 주세요.",
) : Exception()
