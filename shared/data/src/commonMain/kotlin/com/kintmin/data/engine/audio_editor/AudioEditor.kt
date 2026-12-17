package com.kintmin.data.engine.audio_editor

import com.kintmin.domain.audio_edit.model.AudioEditPart
import com.kintmin.domain.audio_edit.model.AudioWaveform
import kotlinx.coroutines.flow.Flow

interface AudioEditor {

    /** 파일의 실제 길이(ms). DB에는 초 단위로만 남아 있어 편집에는 이 값을 쓴다. */
    suspend fun measureDurationMs(audioFileFullPath: String): Result<Long>

    /**
     * 음원을 [bucketCount]개 구간으로 나눠 구간별 최대 진폭을 담는다.
     *
     * 긴 음원도 바로 그리기 시작할 수 있게, 읽는 도중 채워지는 대로 주기적으로 내보내고 다 읽으면
     * 완료된 파형을 마지막으로 내보낸다. 어디까지 채워졌는지는 칸마다 다를 수 있어
     * [AudioWaveform.NOT_READ] 로 가린다. 한 칸도 읽지 못하면 예외로 끝난다.
     */
    fun extractWaveform(audioFileFullPath: String, bucketCount: Int): Flow<AudioWaveform>

    /**
     * [parts]를 순서대로 이어붙인 편집본을 [outputFileFullPath]에 만든다.
     *
     * @return 만들어진 파일의 **실제 측정 길이(ms)**. 조각 길이의 합은 코덱 프레임 경계 때문에
     *   실제 파일과 수십 ms 차이가 날 수 있는데, 플레이어 탐색바가 이 값을 쓰므로 실측값이어야 한다.
     */
    suspend fun render(
        sourceFileFullPath: String,
        parts: List<AudioEditPart>,
        outputFileFullPath: String,
    ): Result<Long>
}
