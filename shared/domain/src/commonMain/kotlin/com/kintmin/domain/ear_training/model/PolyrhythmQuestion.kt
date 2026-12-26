package com.kintmin.domain.ear_training.model

/** 두 리듬이 몇 대 몇인지 묻는다. */
data class PolyrhythmQuestion(
    val answer: Polyrhythm,
    val bpm: Int,
    val tonicMidi: Int,
    val meetingCue: MeetingCue,
) {
    /** 두 리듬이 만나는 바퀴의 첫소리를 무엇으로 도드라지게 하는가. */
    enum class MeetingCue {
        HIGHER_AND_STRONGER,
        STRONGER,
        NONE,
    }
}
