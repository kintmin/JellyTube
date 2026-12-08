package com.kintmin.presentation.ui.pitch_poc

import com.kintmin.domain.pitch.model.VocalNote
import com.kintmin.presentation.port.model.PitchPocModel

data class PitchPocUiState(
    val audioMediaName: String = "",
    val audioFileFullPath: String? = null,
    val selectedModel: PitchPocModel = PitchPocModel.RmvpeInt8_10s,
    val isRunning: Boolean = false,
    val progress: String? = null,
    val result: PitchPocResult? = null,
) {
    companion object {
        fun preview() = PitchPocUiState(
            audioMediaName = "주니퍼 - 하늘 끝에서 흘린 눈물",
            audioFileFullPath = "/music/a.m4a",
            result = PitchPocResult(
                modelLabel = PitchPocModel.RmvpeInt8_10s.label,
                metrics = listOf("곡 길이" to "269초", "추론" to "41.2초 (RTF 0.15)", "최대 PSS" to "812MB"),
                notes = listOf(
                    VocalNote(0, 400, 62),
                    VocalNote(400, 1200, 63),
                    VocalNote(1400, 1700, 67),
                    VocalNote(1800, 2600, 63),
                ),
                durationMs = 3000,
                dumpFilePath = "/sdcard/Android/data/com.kintmin.jellytube.dev/files/pitch_poc/rmvpe.txt",
            ),
        )
    }
}

data class PitchPocResult(
    val modelLabel: String,
    val metrics: List<Pair<String, String>>,
    val notes: List<VocalNote>,
    val durationMs: Long,
    val dumpFilePath: String,
)
