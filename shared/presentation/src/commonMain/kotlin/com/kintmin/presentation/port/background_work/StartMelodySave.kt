package com.kintmin.presentation.port.background_work

/** 멜로디 프로젝트를 곡으로 저장하는 일을 백그라운드 작업으로 넘긴다. */
interface StartMelodySave {

    /** [newMediaName] 이 없으면 원래 곡의 소리를 바꾼다. */
    fun start(projectId: Int, newMediaName: String?): Result<Unit>
}
