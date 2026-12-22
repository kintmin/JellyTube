package com.kintmin.presentation.ui.melody_edit.material

import com.kintmin.domain.audio_edit.model.AudioWaveform
import com.kintmin.domain.melody_studio.model.MelodySound

/** 레이어에 얹은 음원 하나의 지금 상태. */
data class MelodyMaterialUiState(
    /** 원본을 쓸 수 없으면 null. 비밀 곡이 됐을 때 제목이 남아 보이지 않게 한다. */
    val title: String? = null,
    val sound: MelodySound = MelodySound.Preparing,
    /** 지금 원본의 길이. 레이어를 만든 뒤에 곡이 달라졌을 수 있다. */
    val durationMs: Long? = null,
    val waveform: AudioWaveform = AudioWaveform.EMPTY,
)

/** 음원 레이어가 온전히 들리지 않는 이유. */
enum class MelodyAudioProblem(val message: String, val isSaveBlocked: Boolean) {
    Preparing("음원을 불러오는 중입니다", isSaveBlocked = false),
    Disconnected("원본 음원을 찾을 수 없습니다", isSaveBlocked = true),
    OutOfSpace("저장 공간이 모자라 불러오지 못했습니다. 공간을 비우면 이어서 불러옵니다", isSaveBlocked = true),
    Shortened("원본이 짧아져 뒤쪽 소리가 비었습니다", isSaveBlocked = true),
}
