package com.kintmin.domain.melody_studio.model

class MelodyMaterialShortened(
    override val message: String = "얹은 곡이 짧아져 소리가 빠집니다. 레이어를 다시 맞춰 주세요.",
) : Exception()
