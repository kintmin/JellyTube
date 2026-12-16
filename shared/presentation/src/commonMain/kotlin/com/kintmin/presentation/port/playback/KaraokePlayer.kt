package com.kintmin.presentation.port.playback

import com.kintmin.domain.karaoke_pitch.model.PitchNote

/** 원곡에 음표를 [com.kintmin.presentation.port.playback.GuideTone] 으로 겹쳐 들려준다. 메인 재생과 별개다. */
interface KaraokePlayer {

    val isPlaying: Boolean

    val currentPositionMs: Long?

    /** [startAtMs] 부터 재생한다. 이미 같은 곡을 열어 두었으면 그 자리로 옮겨 이어 간다. */
    fun play(audioFileFullPath: String, notes: List<PitchNote>, startAtMs: Long)

    fun pause()

    fun seekTo(positionMs: Long)

    /** 재생 중에도 가이드음에 반영한다. 이미 출력에 넘긴 만큼은 바뀌기 전 음표로 들린다. */
    fun setNotes(notes: List<PitchNote>)

    /** 원곡 없이 그 높이의 가이드음만 짧게 낸다. */
    fun previewNote(midi: Int)

    /** 0..1. 0 이면 가이드음이 나지 않는다. */
    fun setGuideVolume(volume: Float)

    /** 0..1. 가이드음과 따로 줄인다 — 원곡이 크면 가이드음을 키워도 묻히고 클리핑된다. */
    fun setOriginalVolume(volume: Float)

    fun release()
}
