package com.kintmin.domain.playback.model

import com.kintmin.domain.audio_media.model.AudioMedia

data class SleepTimerAnnouncementOptions(
    val selected: AudioMedia? = null,
    /** 비밀모드에서 고른 비밀 곡이 꺼진 뒤에도 남아 있다. 틀기는 하되 이름은 보이지 않는다. */
    val isSelectedHidden: Boolean = false,
    /** 비밀모드가 꺼져 있으면 비어 있다. */
    val secretSelectable: List<AudioMedia> = emptyList(),
    val generalSelectable: List<AudioMedia> = emptyList(),
)
