package com.kintmin.presentation.ui.karaoke_pitch

import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.lyrics.model.LyricsLine

data class KaraokePitchUiState(
    val title: String,
    val durationMs: Long,
    val phase: Phase,
    /** 시각이 있는 줄만 담는다. 비어 있으면 [hasLyricsFile] 로 안내를 가른다. */
    val lyrics: List<LyricsLine>,
    val hasLyricsFile: Boolean,
    val positionMs: Long,
    val isPlaying: Boolean,
    val guideVolume: Float,
    val originalVolume: Float,
) {

    sealed interface Phase {

        data object Loading : Phase

        /** [downloadBytes] 는 분석 전에 받아야 하는 크기다. */
        data class NotAnalyzed(val downloadBytes: Long) : Phase

        /** [progress] 가 null 이면 아직 첫 단계에 들어가지 않았다. */
        data class Analyzing(val progress: KaraokePitchProgress?) : Phase

        /** [detail] 은 원인을 가르지 못한 실패에서만 보여 줄 원문이다. */
        data class Failed(val failure: Failure, val detail: String? = null) : Phase

        data class Analyzed(val notes: List<PitchNote>) : Phase
    }

    enum class Failure { Download, Integrity, UnsupportedDevice, Decode, NoVoice, Unknown }

    val notes: List<PitchNote> get() = (phase as? Phase.Analyzed)?.notes.orEmpty()

    companion object {

        fun getEmpty(): KaraokePitchUiState = KaraokePitchUiState(
            title = "",
            durationMs = 0,
            phase = Phase.Loading,
            lyrics = emptyList(),
            hasLyricsFile = false,
            positionMs = 0,
            isPlaying = false,
            guideVolume = DEFAULT_GUIDE_VOLUME,
            originalVolume = 1f,
        )

        fun getMock(): KaraokePitchUiState = getEmpty().copy(
            title = "하늘 끝에서 흘린 눈물",
            durationMs = 240_000,
            phase = Phase.Analyzed(
                listOf(
                    PitchNote(1_000, 1_600, 64),
                    PitchNote(1_700, 2_200, 67),
                    PitchNote(2_300, 3_400, 69),
                    PitchNote(3_600, 4_000, 67),
                    PitchNote(4_100, 5_200, 64),
                    PitchNote(5_500, 6_100, 62),
                    PitchNote(6_200, 7_500, 60),
                ),
            ),
            lyrics = listOf(
                LyricsLine(timeMs = 900, text = "하늘 끝에서 흘린 눈물이"),
                LyricsLine(timeMs = 5_400, text = "바람이 되어 너에게 닿기를"),
            ),
            hasLyricsFile = true,
            positionMs = 2_500,
        )

        const val DEFAULT_GUIDE_VOLUME = 0.5f
    }
}
