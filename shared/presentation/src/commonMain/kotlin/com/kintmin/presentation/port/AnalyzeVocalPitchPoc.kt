package com.kintmin.presentation.port

import com.kintmin.presentation.port.model.PitchPocModel
import com.kintmin.presentation.port.model.PitchPocReport

/** 음정 PoC: 곡 하나의 보컬 음정을 기기에서 뽑으며 시간·메모리·발열을 잰다. Android debug 에만 있다. */
interface AnalyzeVocalPitchPoc {

    suspend fun analyze(
        audioFileFullPath: String,
        model: PitchPocModel,
        onProgress: (String) -> Unit,
    ): Result<PitchPocReport>
}
