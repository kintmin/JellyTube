package com.kintmin.domain.melody_studio.model

class MelodyMaterialOutOfSpace(
    override val message: String = "저장 공간이 부족해 음원을 불러올 수 없습니다.",
) : Exception()
