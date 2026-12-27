package com.kintmin.domain.melody_studio.model

class MelodyAlreadySaving(
    override val message: String = "이 프로젝트를 이미 저장하고 있습니다.",
) : Exception()
